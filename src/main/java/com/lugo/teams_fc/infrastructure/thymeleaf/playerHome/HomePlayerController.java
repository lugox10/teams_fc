package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.JugadorParaRegistroDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/web/player")
public class HomePlayerController {

    private final PlayerService playerService;
    private final PlayerStatsService statsService;
    private final MatchService matchService;
    private final ParticipationService participationService;

    public HomePlayerController(PlayerService playerService, PlayerStatsService statsService,
                                MatchService matchService, ParticipationService participationService) {
        this.playerService = playerService;
        this.statsService = statsService;
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/home")
    public String homePlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("username", user.getUsername());
        model.addAttribute("rol", "JUGADOR");

        // 👇 Esto es necesario para que tu vista pueda usar ${player}
        model.addAttribute("player", playerService.findByUsername(user.getUsername()));


        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();

        if (optionalMatch.isPresent()) {
            Match match = optionalMatch.get();
            model.addAttribute("match", match);

            // Solo si hay encuentro actual cargamos confirmados
            List<JugadorParaRegistroDTO> jugadoresConfirmados = matchService.listarConfirmadosDelEncuentroActual();
            model.addAttribute("jugadoresConfirmados", jugadoresConfirmados);
        } else {
            model.addAttribute("match", null);
            model.addAttribute("jugadoresConfirmados", Collections.emptyList());
        }

        return "player/home-player";
    }
    @GetMapping("/perfil")
    public String perfilPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("player", playerService.findByUsername(user.getUsername()));
        try {
            model.addAttribute("stats", statsService.obtenerStatsPorUsername(user.getUsername()));
        } catch (Exception e) {
            model.addAttribute("stats", new PlayerStatsDTO());
        }

        return "player/perfil";
    }

    @GetMapping("/stats")
    public String statsPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("estadisticas", statsService.obtenerStatsPorUsername(user.getUsername()));
        return "player/stats";
    }
}
