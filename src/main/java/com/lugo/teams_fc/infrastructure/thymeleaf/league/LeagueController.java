package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.*;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.application.service.services.MatchService;
import com.lugo.teams_fc.application.service.services.PlanLimitsService;
import com.lugo.teams_fc.application.service.services.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.infrastructure.thymeleaf.adminHome.AdminPanelController;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/web/league")
@RequiredArgsConstructor
public class LeagueController {

    private static final Logger log = LoggerFactory.getLogger(AdminPanelController.class);
    private final LeagueService leagueService;
    private final ActiveLeagueService activeLeagueService;
    private final SubscriptionService subscriptionService;
    private final MatchService matchService;
    private final UserLeagueRepository userLeagueRepository;
    private final PlanLimitsService planLimitsService;



    @Value("${epayco.public.key}")
    private String epaycoPublicKey;

    @Value("${app.base-url}")
    private String baseUrl;




    @GetMapping("/plan")
    public String mostrarPlanes(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        LeagueDTO liga = leagueService.getCurrentUserLeague();
        model.addAttribute("liga", liga);

        // Límites (solo los planes que vamos a mostrar)
        Map<String, PlanLimits> limites = new HashMap<>();
        for (SubscriptionPlan plan : SubscriptionPlan.values()) {
            // Omitimos UNLIMITED_YEAR porque no lo mostramos
            if (plan == SubscriptionPlan.UNLIMITED_YEAR) continue;
            limites.put(plan.name(), planLimitsService.getLimitsForPlan(plan));
        }
        model.addAttribute("limites", limites);

        // Precios en USD (base) y COP (calculado)
        double usdToCopRate = 3700.0; // tasa actual
        Map<String, Double> usdPrices = new HashMap<>();
        Map<String, Integer> copPrices = new HashMap<>();

        usdPrices.put("FREE", 0.0);
        usdPrices.put("BASIC", 9.9);
        usdPrices.put("BASIC_PLUS", 18.9);
        usdPrices.put("PRO", 27.9);
        usdPrices.put("ELITE", 35.0);
        usdPrices.put("PREMIUM", 50.0);
        // UNLIMITED_YEAR no se incluye

        for (Map.Entry<String, Double> entry : usdPrices.entrySet()) {
            int cop = (int) Math.round(entry.getValue() * usdToCopRate);
            copPrices.put(entry.getKey(), cop);
        }

        model.addAttribute("usdPrices", usdPrices);
        model.addAttribute("copPrices", copPrices);
        model.addAttribute("usdRate", usdToCopRate);

        // Datos para el botón de pago (ePayco)
        model.addAttribute("baseUrl", baseUrl);
        model.addAttribute("epaycoPublicKey", epaycoPublicKey.trim());

        return "subscription/planes";
    }

    @GetMapping("/mi-liga")
    public String verMiLiga(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        try {
            LeagueDTO liga = leagueService.getCurrentUserLeague();
            model.addAttribute("liga", liga);

            List<UserLeague> members = userLeagueRepository.findByLeagueIdWithPlayer(liga.getId());
            List<Map<String, Object>> miembrosDTO = new ArrayList<>();
            for (UserLeague ul : members) {
                Player p = ul.getPlayer();
                Map<String, Object> map = new HashMap<>();
                map.put("playerId", p.getId());
                map.put("userName", p.getUserName());
                map.put("nombreCompleto", p.getName() + (p.getLastName() != null ? " " + p.getLastName() : ""));
                map.put("role", ul.getRole());
                map.put("joinedAt", ul.getJoinedAt());
                miembrosDTO.add(map);
            }
            model.addAttribute("miembros", miembrosDTO);

            boolean esAdmin = leagueService.isCurrentUserAdminOfLeague(liga.getId());
            model.addAttribute("esAdmin", esAdmin);

            try {
                LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague();
                model.addAttribute("info", info);
            } catch (Exception e) {
                log.error("Error al obtener info de partidos: {}", e.getMessage());
                model.addAttribute("info", null);
            }
            return "leagues/mi-liga";
        } catch (Exception e) {
            log.error("Error al cargar mi liga: {}", e.getMessage(), e);
            model.addAttribute("error", "No se pudo cargar tu liga: " + e.getMessage());
            model.addAttribute("miembros", Collections.emptyList());
            model.addAttribute("liga", null);
            model.addAttribute("esAdmin", false);
            model.addAttribute("info", null);
            return "leagues/mi-liga";
        }
    }

    @GetMapping("/crear")
    public String mostrarFormCrear(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        if (activeLeagueService.getCurrentPlayer().getLeagueId() != null) {
            return "redirect:/web/league/mi-liga";
        }
        model.addAttribute("createRequest", new CreateLeagueRequest());
        return "leagues/crear";
    }

    @PostMapping("/crear")
    public String crearLiga(@Valid @ModelAttribute("createRequest") CreateLeagueRequest request,
                            BindingResult result,
                            @RequestParam("logo") MultipartFile logo,
                            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "leagues/crear";
        }
        request.setLogo(logo);
        try {
            LeagueDTO nueva = leagueService.createLeague(request);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Liga '" + nueva.getName() + "' creada con éxito.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/home";
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error al subir el logo: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/league/crear";
        }
    }

    @GetMapping("/editar")
    public String mostrarFormEditar(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        LeagueDTO liga = leagueService.getCurrentUserLeague();

        // Obtener la suscripción para saber qué planes permiten privada
        Subscription subscription = subscriptionService.getActiveSubscription(liga.getId());
        PlanLimits limits = planLimitsService.getLimitsForPlan(subscription.getPlan());

        // Determinar si puede cambiar a privada
        boolean puedeSerPrivada = limits.isPrivateLeaguesAllowed();

        UpdateLeagueRequest updateRequest = new UpdateLeagueRequest();
        updateRequest.setName(liga.getName());
        updateRequest.setVisibility(liga.getVisibility());  // ← Visibilidad actual de la liga
        updateRequest.setMaxPlayers(liga.getMaxPlayers());

        model.addAttribute("updateRequest", updateRequest);
        model.addAttribute("ligaId", liga.getId());
        model.addAttribute("visibilidades", LeagueVisibility.values());
        model.addAttribute("puedeSerPrivada", puedeSerPrivada);
        model.addAttribute("planActual", subscription.getPlan());

        // Log para debug
        log.info("=== EDITAR LIGA ===");
        log.info("Liga ID: {}", liga.getId());
        log.info("Visibilidad actual: {}", liga.getVisibility());
        log.info("Plan actual: {}", subscription.getPlan());
        log.info("Puede ser privada: {}", puedeSerPrivada);

        return "leagues/editar";
    }


    @PostMapping("/editar/{id}")
    public String editarLiga(@PathVariable Long id,
                             @Valid @ModelAttribute("updateRequest") UpdateLeagueRequest request,
                             BindingResult result,
                             @RequestParam(value = "logo", required = false) MultipartFile logo,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "leagues/editar";
        }
        request.setLogo(logo);
        try {
            leagueService.updateLeague(id, request);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Liga actualizada correctamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error al actualizar el logo: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/league/mi-liga";
    }

    @PostMapping("/{id}/toggle-visibility")
    public String toggleVisibility(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            leagueService.toggleVisibility(id);
            redirectAttributes.addFlashAttribute("alertMessage", "Visibilidad de la liga actualizada.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/league/mi-liga";
    }

    @PostMapping("/admin/promote/{playerId}")
    public String promoverAAdmin(@PathVariable Long playerId,
                                 @AuthenticationPrincipal UserDetailsImpl user,
                                 RedirectAttributes redirectAttributes) {
        try {
            leagueService.promoteToAdmin(playerId);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Jugador promovido a administrador.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/league/admin/gestion";
    }

    @PostMapping("/admin/revoke/{playerId}")
    public String revocarAdmin(@PathVariable Long playerId,
                               @AuthenticationPrincipal UserDetailsImpl user,
                               RedirectAttributes redirectAttributes) {
        try {
            leagueService.revokeAdmin(playerId);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Administrador revocado.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/league/admin/gestion";
    }

    @PostMapping("/plan/update")
    public String actualizarPlan(@RequestParam SubscriptionPlan nuevoPlan,
                                 @AuthenticationPrincipal UserDetailsImpl user,
                                 RedirectAttributes redirectAttributes) {
        try {
            LeagueDTO liga = leagueService.getCurrentUserLeague();
            subscriptionService.updatePlan(liga.getId(), nuevoPlan, true);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Plan actualizado correctamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/league/mi-liga";
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/league/plan";
        } catch (Exception e) {
            log.error("Error inesperado al actualizar el plan", e);
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/league/plan";
        }
    }

    @GetMapping("/matches/info")
    public String verInfoPartidos(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        try {
            LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague();
            model.addAttribute("info", info);
        } catch (Exception e) {
            model.addAttribute("error", "No se pudo obtener información de partidos: " + e.getMessage());
        }
        return "subscription/matches-info";
    }

    @GetMapping("/web/login")
    public String loginForm(@RequestParam(required = false) Long ligaId, Model model) {
        model.addAttribute("ligaId", ligaId);
        return "auth/login";
    }

    @GetMapping("/api/search")
    @ResponseBody
    public List<LeagueDTO> buscarLigasApi(@RequestParam("term") String term) {
        return leagueService.searchLeagues(term);
    }

    @GetMapping("/admin/panel")
    public String panelAdmin(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        LeagueDTO liga = leagueService.getCurrentUserLeague();
        if (!leagueService.isCurrentUserAdminOfLeague(liga.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos de administrador");
        }
        model.addAttribute("liga", liga);
        return "leagues/admin-panel";
    }

    @PostMapping("/admin/update-role")
    public String updateRole(@RequestParam Long playerId,
                             @RequestParam String role,
                             @AuthenticationPrincipal UserDetailsImpl user,
                             RedirectAttributes redirectAttributes) {
        try {
            LeagueDTO liga = leagueService.getCurrentUserLeague();
            if (!leagueService.isCurrentUserAdminOfLeague(liga.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos de administrador");
            }
            if ("ADMIN".equals(role)) {
                leagueService.promoteToAdmin(playerId);
            } else {
                leagueService.revokeAdmin(playerId);
            }
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Rol actualizado correctamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
        }
        return "redirect:/web/league/admin/gestion";
    }

    @PostMapping("/admin/crear")
    public String crearAdministrador(@Valid @ModelAttribute("crearAdminRequest") CrearAdminRequest request,
                                     BindingResult result,
                                     @AuthenticationPrincipal UserDetailsImpl user,
                                     RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.crearAdminRequest", result);
            redirectAttributes.addFlashAttribute("crearAdminRequest", request);
            redirectAttributes.addFlashAttribute("showModal", true);
            return "redirect:/web/league/admin/gestion";
        }
        try {
            LeagueDTO liga = leagueService.getCurrentUserLeague();
            String passwordGenerada = leagueService.crearNuevoAdministrador(request, liga.getId());
            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ Nuevo administrador creado. Se han enviado las credenciales al correo: " + request.getEmail());
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("crearAdminRequest", request);
            redirectAttributes.addFlashAttribute("showModal", true);
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (Exception e) {
            log.error("Error al crear administrador", e);
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("crearAdminRequest", request);
            redirectAttributes.addFlashAttribute("showModal", true);
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/league/admin/gestion";
    }

    @GetMapping("/admin/gestion")
    public String gestionAdministradores(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size,
                                         Model model,
                                         @AuthenticationPrincipal UserDetailsImpl user) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        LeagueDTO liga = leagueService.getLeagueById(leagueId);

        // Paginación usando el repositorio que devuelve UserLeague con Player cargado
        Pageable pageable = PageRequest.of(page, size, Sort.by("joinedAt").descending());
        Page<UserLeague> membersPage = userLeagueRepository.findByLeagueIdWithPlayer(leagueId, pageable);

        // Convertir a Map con los mismos campos que espera la vista
        List<Map<String, Object>> miembrosDTO = membersPage.getContent().stream()
                .map(ul -> {
                    Player p = ul.getPlayer();
                    Map<String, Object> map = new HashMap<>();
                    map.put("playerId", p.getId());
                    map.put("userName", p.getUserName());
                    map.put("nombreCompleto", p.getName() + (p.getLastName() != null ? " " + p.getLastName() : ""));
                    map.put("email", p.getPersonalData() != null ? p.getPersonalData().getEmail() : null);
                    map.put("role", ul.getRole());
                    map.put("joinedAt", ul.getJoinedAt());
                    return map;
                })
                .collect(Collectors.toList());

        model.addAttribute("liga", liga);
        model.addAttribute("miembros", miembrosDTO);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", membersPage.getTotalPages());
        model.addAttribute("size", size);
        model.addAttribute("crearAdminRequest", new CrearAdminRequest());

        return "leagues/gestion-admins";
    }

    @GetMapping("/matches/quota")
    @ResponseBody
    public MatchQuotaInfo getQuota() {
        LeagueDTO liga = leagueService.getCurrentUserLeague();
        return subscriptionService.getMatchQuotaInfo(liga.getId());
    }


}