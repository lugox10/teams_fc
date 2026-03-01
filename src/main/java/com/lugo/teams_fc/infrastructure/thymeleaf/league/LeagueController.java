package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.CreateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UpdateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.application.service.LeagueService;
import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.LeagueVisibility;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/web/league")
@RequiredArgsConstructor
public class LeagueController {

    private final LeagueService leagueService;
    private final ActiveLeagueService activeLeagueService;

    @GetMapping("/mi-liga")
    public String verMiLiga(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        try {
            LeagueDTO liga = leagueService.getCurrentUserLeague();
            model.addAttribute("liga", liga);
            List<UserLeagueDTO> miembros = leagueService.getLeagueMembers(liga.getId());
            model.addAttribute("miembros", miembros);
            return "leagues/detalle";
        } catch (Exception e) {
            return "redirect:/web/league/crear";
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
            return "redirect:/web/league/mi-liga";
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
        UpdateLeagueRequest updateRequest = new UpdateLeagueRequest();
        updateRequest.setName(liga.getName());
        updateRequest.setMaxPlayers(liga.getMaxPlayers());
        model.addAttribute("updateRequest", updateRequest);
        model.addAttribute("ligaId", liga.getId());
        model.addAttribute("visibilidades", LeagueVisibility.values());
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



    @GetMapping("/web/login")
    public String loginForm(@RequestParam(required = false) Long ligaId, Model model) {
        model.addAttribute("ligaId", ligaId);
        return "auth/login";
    }


    @PostMapping("/{id}/toggle-visibility")
    public String toggleVisibility(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            leagueService.toggleVisibility(id);
            redirectAttributes.addFlashAttribute("alertMessage", "Visibilidad de la liga actualizada.");
            redirectAttributes.addFlashAttribute("alertType", "success");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "Error: " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
        }
        return "redirect:/web/league/mi-liga"; // O a donde quieras redirigir
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String buscar, Model model) {
        List<LeagueDTO> ligas = leagueService.searchLeagues(buscar); // ahora devuelve todas
        model.addAttribute("ligas", ligas);
        return "inicio-fifa";
    }

    @GetMapping("/api/search")
    @ResponseBody
    public List<LeagueDTO> buscarLigasApi(@RequestParam("term") String term) {
        return leagueService.searchLeagues(term);
    }


}