package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.service.services.MatchService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomePublicoController {

    private final MatchService matchService;

    public HomePublicoController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/web/home")
    public String home(@RequestParam(required = false) Long ligaId, Model model) {
        try {
            SeeCurrentMeetingDTO encuentro = null;
            String fotoCanchapath = null;
            LeagueMatchesInfoDTO info = null;

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAuthenticated = auth != null && auth.isAuthenticated()
                    && !"anonymousUser".equals(auth.getPrincipal());

            if (ligaId != null) {
                // Visitante con liga específica
                encuentro = matchService.verEncuentroActualPorLiga(ligaId).orElse(null);
                try {
                    info = matchService.getMatchesInfoForLeague(ligaId);
                    if (info != null && info.getMatches() != null) {
                        info.getMatches().stream().limit(3).forEach(m ->
                                System.out.println("Partido " + m.getId() + " fotoUrl: " + m.getFotoUrl())
                        );
                    }// obtiene TODOS los partidos
                } catch (Exception e) {
                    // ignorar
                }
            } else if (isAuthenticated) {
                // Usuario autenticado: su liga activa
                encuentro = matchService.verEncuentroActual();
                info = matchService.getMatchesInfoForCurrentLeague(); // TODOS los partidos
            }

            if (encuentro != null) {
                fotoCanchapath = (encuentro.getFotoCancha() != null)
                        ? "/uploads/" + encuentro.getFotoCancha()
                        : null;
            }

            // ===== AHORA PASAMOS TODOS LOS PARTIDOS, SIN FILTRAR EL ACTUAL =====
            model.addAttribute("encuentro", encuentro);          // puede ser null, pero ya no lo usamos en la vista (lo eliminaremos)
            model.addAttribute("fotoCanchapath", fotoCanchapath); // también podemos eliminarlo si no se usa
            model.addAttribute("partidosDelMes", info != null ? info.getMatches() : null);
            model.addAttribute("ligaId", ligaId);
        } catch (Exception e) {
            model.addAttribute("encuentro", null);
            model.addAttribute("fotoCanchapath", null);
            model.addAttribute("partidosDelMes", null);
            model.addAttribute("ligaId", ligaId);
        }

        return "auth/home";
    }
}