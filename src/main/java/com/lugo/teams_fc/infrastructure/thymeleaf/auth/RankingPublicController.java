package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.application.service.RankingService;

import com.lugo.teams_fc.infrastructure.thymeleaf.RankingHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
                             @RequestParam(value = "top", required = false, defaultValue = "10") int top) {
        try {
            List<PlayerRankingDTO> ranking = rankingService.obtenerRanking(top);

            if (ranking == null || ranking.isEmpty()) {
                log.warn("⚠️ Ranking vacío o nulo. Intento fallback con playerService.obtenerRankingGeneral()");
                // fallback seguro por si en algún refactor aún usás PlayerService
                ranking = rankingService != null ? rankingService.obtenerRanking(top) : Collections.emptyList();
                if (ranking == null) ranking = Collections.emptyList();
            }

            model.addAttribute("ranking", ranking);
            model.addAttribute("topGoleadores", rankingService.obtenerTopGoleadores(top));
            model.addAttribute("topAsistidores", rankingService.obtenerTopAsistidores(top));

            model.addAttribute("top", top);
            model.addAttribute("rankingHelper", rankingHelper);

            return "auth/ranking";

        } catch (Exception e) {
            log.error("💥 Error al cargar el ranking de cracks", e);
            model.addAttribute("rankingError", "Error al cargar el ranking. Intenta más tarde.");
            model.addAttribute("ranking", Collections.emptyList());
            model.addAttribute("topGoleadores", Collections.emptyList());
            model.addAttribute("topAsistidores", Collections.emptyList());
            model.addAttribute("promedioGoles", 0.0);
            model.addAttribute("promedioAsistencias", 0.0);
            model.addAttribute("top", top);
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
