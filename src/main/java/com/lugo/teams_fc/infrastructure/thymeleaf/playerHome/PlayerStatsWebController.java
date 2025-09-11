package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import lombok.RequiredArgsConstructor;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/web/stats")
@RequiredArgsConstructor
public class PlayerStatsWebController {

    private final PlayerStatsService statsService;
    private final PlayerService playerService;
    private final ParticipationService participationService;

    // ===================== BÚSQUEDA =====================
    @GetMapping("/buscar")
    public String buscarStats(@RequestParam(name = "userName", required = false) String username,
                              Model model) {
        String query = (username != null) ? username.trim() : "";

        List<PlayerDTO> resultados = List.of();

        if (!query.isEmpty()) {
            try {
                resultados = playerService.searchByUsernameOrNameOrLastName(query);
                if (resultados == null) resultados = List.of();
            } catch (Exception e) {
                LoggerFactory.getLogger(getClass())
                        .warn("Error buscando players con query '{}': {}", query, e.getMessage());
                resultados = List.of();
            }
        }

        model.addAttribute("resultados", resultados);
        model.addAttribute("query", query);

        // serializar para JS
        try {
            String resultadosJson = new ObjectMapper().writeValueAsString(resultados);
            model.addAttribute("resultadosJson", resultadosJson);
        } catch (Exception e) {
            model.addAttribute("resultadosJson", "[]");
        }

        // si hay exactamente un resultado -> redirigir a sus stats
        if (resultados.size() == 1 && resultados.get(0).getUserName() != null) {
            return "redirect:/web/stats/" + resultados.get(0).getUserName();
        }

        return "player/buscador";
    }

    @GetMapping("/busqueda")
    public String mostrarBuscador(Model model) {
        List<PlayerDTO> jugadores = playerService.findAll();
        model.addAttribute("jugadores", jugadores);
        return "player/buscador";
    }

    // ===================== RANKINGS =====================
    @GetMapping("/ranking/goleadores")
    public String rankingGoleadores(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorGoles());
        return "player/ranking-goleadores";
    }

    @GetMapping("/ranking/asistencias")
    public String rankingAsistencias(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorAsistencias());
        return "player/ranking-asistencias";
    }

    // ===================== ESTADÍSTICAS DE JUGADOR =====================
    @GetMapping("/{userName}")
    public String verEstadisticasJugador(@PathVariable("userName") String userName,
                                         Authentication auth,
                                         Model model) {
        PlayerDTO player = playerService.findByUsername(userName);
        if (player == null) {
            model.addAttribute("error", "Jugador no encontrado: " + userName);
            model.addAttribute("resultados", List.of());
            model.addAttribute("query", userName);
            return "player/buscador";
        }
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(userName);
            if (stats == null) stats = new PlayerStatsDTO();
        } catch (Exception e) {
            stats = new PlayerStatsDTO();
        }

        ParticipationStatusDTO estado = new ParticipationStatusDTO();
        try {
            ParticipationStatusDTO tmp = participationService.obtenerEstadoDetalladoParticipacion(userName);
            if (tmp != null) estado = tmp;
        } catch (Exception e) {
            estado = new ParticipationStatusDTO();
        }

        List<PositionDisponibilidadDTO> posicionesDisponibles;
        try {
            posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            if (posicionesDisponibles == null) posicionesDisponibles = Collections.emptyList();
        } catch (Exception e) {
            posicionesDisponibles = Collections.emptyList();
        }

        model.addAttribute("player", player);
        model.addAttribute("stats", stats);
        model.addAttribute("estadoParticipacion", estado);
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        return "player/player-stats";
    }
}
