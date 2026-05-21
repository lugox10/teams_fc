package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.services.PlayerStatsService;
import com.lugo.teams_fc.application.service.services.RankingService;

import com.lugo.teams_fc.infrastructure.thymeleaf.RankingHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collections;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/web/public/ranking")
@RequiredArgsConstructor
public class RankingPublicController {

    private final RankingService rankingService;
    private final PlayerStatsService playerStatsService;// se mantiene por compatibilidad si lo necesitás
    private final RankingHelper rankingHelper;

    @GetMapping
    public String verRanking(Model model,
                             @RequestParam(value = "top", required = false, defaultValue = "10") int top,
                             @RequestParam(required = false) Long ligaId) { // nuevo parámetro

        try {
            List<PlayerRankingDTO> ranking;
            List<PlayerRankingDTO> topGoleadores;
            List<PlayerRankingDTO> topAsistidores;

            if (ligaId != null) {
                // Ranking de una liga específica (pública)
                ranking = rankingService.obtenerRanking(top, ligaId);
                topGoleadores = rankingService.obtenerTopGoleadores(top, ligaId);
                topAsistidores = rankingService.obtenerTopAsistidores(top, ligaId);
            } else {
                // Sin ligaId: depende de autenticación
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                boolean isAuthenticated = auth != null && auth.isAuthenticated()
                        && !"anonymousUser".equals(auth.getPrincipal());
                if (isAuthenticated) {
                    ranking = rankingService.obtenerRanking(top);
                    topGoleadores = rankingService.obtenerTopGoleadores(top);
                    topAsistidores = rankingService.obtenerTopAsistidores(top);
                } else {
                    // Usuario anónimo sin liga: no mostrar ranking
                    ranking = Collections.emptyList();
                    topGoleadores = Collections.emptyList();
                    topAsistidores = Collections.emptyList();
                    model.addAttribute("rankingError", "Debes seleccionar una liga para ver el ranking.");
                }
            }

            model.addAttribute("ranking", ranking);
            model.addAttribute("topGoleadores", topGoleadores);
            model.addAttribute("topAsistidores", topAsistidores);
            model.addAttribute("top", top);
            model.addAttribute("ligaId", ligaId); // para usarlo en la vista si es necesario
            model.addAttribute("rankingHelper", rankingHelper);

            return "auth/ranking";

        } catch (Exception e) {
            log.error("💥 Error al cargar el ranking de cracks", e);
            model.addAttribute("rankingError", "Error al cargar el ranking. Intenta más tarde.");
            model.addAttribute("ranking", Collections.emptyList());
            model.addAttribute("topGoleadores", Collections.emptyList());
            model.addAttribute("topAsistidores", Collections.emptyList());
            model.addAttribute("top", top);
            model.addAttribute("ligaId", ligaId);
            model.addAttribute("rankingHelper", rankingHelper);
            return "auth/ranking";
        }
    }

    @GetMapping("/web/player/{username}/stats")
    public String verStatsJugador(@PathVariable String username, Model model) {
        PlayerStatsDTO stats = playerStatsService.obtenerStatsPorUsername(username);

        model.addAttribute("stats", stats);
        model.addAttribute("player", stats.getJugador());
        model.addAttribute("promedioGoles", stats.getPromedioGlobalGoles());
        model.addAttribute("promedioAsistencias", stats.getPromedioGlobalAsistencias());

        // ✅ AQUÍ VAN
        double pctGoles = Math.min(stats.getPromedioGlobalGoles() * 10, 100);
        double pctAsist = Math.min(stats.getPromedioGlobalAsistencias() * 10, 100);

        model.addAttribute("pctGoles", pctGoles);
        model.addAttribute("pctAsist", pctAsist);


        return "auth/player-stats";
    }


}
