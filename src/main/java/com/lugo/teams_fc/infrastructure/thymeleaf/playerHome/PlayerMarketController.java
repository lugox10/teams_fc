package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketFilterDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketProfileDTO;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
import com.lugo.teams_fc.application.service.services.PlayerMarketService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/player-market")
@RequiredArgsConstructor
public class PlayerMarketController {

    private final PlayerMarketService playerMarketService;
    private final UserLeagueRepository userLeagueRepository;
    private final MatchRepository encuentroRepository;
    private final ConvocatoriaService convocatoriaService; // ← añade esto en el constructor// Inyectado


    @PostMapping("/convocar")
    @ResponseBody
    public ResponseEntity<?> convocarJugador(@RequestParam Long jugadorId,
                                             @RequestParam(required = false) Long encuentroId,
                                             @RequestParam(required = false) String equipoAsignado,
                                             @RequestParam(required = false) String mensaje) {
        try {
            Long adminId = SecurityUtils.getCurrentPlayerId();
            if (adminId == null) {
                return ResponseEntity.status(401).body("No autenticado");
            }

            // Necesitas obtener la ligaId del admin actual
            Long ligaId = userLeagueRepository.findFirstByPlayerIdAndRole(adminId, "ADMIN")
                    .map(ul -> ul.getLeague().getId())
                    .orElseThrow(() -> new RuntimeException("No eres admin de ninguna liga"));

            ConvocatoriaRequestDTO request = new ConvocatoriaRequestDTO();
            request.setJugadorId(jugadorId);
            request.setEncuentroId(encuentroId);
            request.setMensajePersonalizado(mensaje);

            convocatoriaService.crearConvocatoria(request, adminId, ligaId);
            return ResponseEntity.ok("Convocatoria enviada exitosamente");
        } catch (Exception e) {
            log.error("Error al enviar convocatoria", e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }


    @GetMapping("/apply")
    public String showApplyForm(Model model) {
        // 1. Verificar autenticación
        if (!SecurityUtils.isAuthenticated()) {
            return "redirect:/web/login?redirect=/player-market/apply";
        }

        Long playerId = SecurityUtils.getCurrentPlayerId();
        String username = SecurityUtils.getCurrentUsername();
        log.info("🧑‍💻 Player ID desde SecurityUtils: {}, Usuario: {}", playerId, username);

        if (playerId == null) {
            return "redirect:/web/login?redirect=/player-market/apply";
        }

        // 2. Verificar que pertenece a al menos una liga
        boolean hasLeague = userLeagueRepository.existsByPlayerId(playerId);
        if (!hasLeague) {
            return "redirect:/web/league/join-or-create?redirect=/player-market/apply";
        }

        // 3. Obtener perfil existente o crear uno nuevo vacío
        PlayerMarketProfileDTO profile = playerMarketService.getProfileByPlayerId(playerId);
        if (profile == null) {
            profile = new PlayerMarketProfileDTO();
            profile.setPlayerId(playerId);
            profile.setActive(true);
            profile.setVisible(true);
            profile.setAcceptsInvitations(true);
            profile.setFee(0);   // ✅ valor por defecto para evitar null
            log.info("✨ Creando nuevo perfil (vacío) para playerId={}", playerId);

        } else {
            log.info("📋 Perfil cargado para playerId={}: active={}, visible={}, weekends={}, weekdays={}, invites={}",
                    playerId,
                    profile.isActive(),
                    profile.isVisible(),
                    profile.isWeekendsAvailable(),
                    profile.isWeekdaysAvailable(),
                    profile.isAcceptsInvitations());
        }

        model.addAttribute("profile", profile);
        return "player-market/apply";
    }

    @PostMapping("/profile")
    public String saveProfile(@Valid @ModelAttribute("profile") PlayerMarketProfileDTO dto,
                              BindingResult result,
                              Model model) {
        Long playerId = SecurityUtils.getCurrentPlayerId();
        if (playerId == null) {
            return "redirect:/web/login";
        }
        dto.setPlayerId(playerId);

        if (result.hasErrors()) {
            log.error("❌ Errores de validación: {}", result.getAllErrors());
            model.addAttribute("profile", dto);
            return "player-market/apply";
        }

        log.info("💾 Guardando perfil para playerId={}: active={}, visible={}, weekends={}, weekdays={}, invites={}",
                playerId,
                dto.isActive(),
                dto.isVisible(),
                dto.isWeekendsAvailable(),
                dto.isWeekdaysAvailable(),
                dto.isAcceptsInvitations());

        playerMarketService.createOrUpdateProfile(dto);
        return "redirect:/player-market/apply?success";
    }

    @GetMapping("/market")
    public String marketPage(@ModelAttribute PlayerMarketFilterDTO filter, Model model) {
        log.info("Filtro recibido: {}", filter);
        var players = playerMarketService.searchPlayers(filter);
        model.addAttribute("players", players);
        model.addAttribute("filter", filter);

        // Verificar si el usuario autenticado es admin de alguna liga
        boolean isAdmin = false;
        Long leagueId = null;
        if (SecurityUtils.isAuthenticated()) {
            Long playerId = SecurityUtils.getCurrentPlayerId();
            if (playerId != null) {
                var userLeague = userLeagueRepository.findFirstByPlayerIdAndRole(playerId, "ADMIN");
                if (userLeague.isPresent()) {
                    isAdmin = true;
                    leagueId = userLeague.get().getLeague().getId();
                    // Obtener encuentros próximos de esa liga para el modal
                    List<Match> encuentrosProximos = encuentroRepository.findByLeagueIdAndEstadoIn(leagueId,
                            List.of(EstadoEncuentro.PENDIENTE, EstadoEncuentro.ACTUAL));
                    model.addAttribute("encuentrosProximos", encuentrosProximos);
                }
            }
        }
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("leagueId", leagueId);

        return "player-market/market";
    }


}