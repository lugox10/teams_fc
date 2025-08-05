package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Collections;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/web/public/ranking")
@RequiredArgsConstructor
public class RankingPublicController {

    private final PlayerService playerService;

    /**
     * Muestra el ranking general de jugadores (cracks) en la vista pública.
     * Se accede vía /web/public/ranking
     */
    @GetMapping
    public String verRanking(Model model) {
        try {
            List<PlayerRankingDTO> ranking = playerService.obtenerRankingGeneral();

            if (ranking == null || ranking.isEmpty()) {
                log.warn("⚠️ Ranking vacío o nulo. ¿No hay participaciones aún?");
                ranking = Collections.emptyList(); // Evita error en Thymeleaf
            }

            model.addAttribute("ranking", ranking);
            return "auth/ranking";

        } catch (Exception e) {
            log.error("💥 Error al cargar el ranking de cracks", e);
            model.addAttribute("rankingError", "Error al cargar el ranking. Intenta más tarde.");
            return "auth/ranking"; // Reutilizamos la vista, pero con mensaje de error
        }
    }
}
