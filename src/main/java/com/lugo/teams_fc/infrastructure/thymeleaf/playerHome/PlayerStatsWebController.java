package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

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
    public String buscarStats(@RequestParam(name = "userName") String username, Model model) {
        if (username == null || username.trim().isEmpty()) {
            model.addAttribute("resultados", List.of());
            model.addAttribute("query", "");
            return "player/busqueda";
        }

        List<PlayerDTO> resultados;
        try {
            resultados = playerService.searchByUsernameOrNameOrLastName(username.trim());
        } catch (Exception e) {
            resultados = List.of();
        }

        model.addAttribute("resultados", resultados);
        model.addAttribute("query", username);

        if (resultados.size() == 1) {
            return "redirect:/web/stats/" + resultados.get(0).getUserName();
        }

        return "player/busqueda";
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
    @GetMapping("/{username}")
    public String verEstadisticasJugador(@PathVariable String username,
                                         Authentication auth,
                                         Model model) {
        // 1. Buscar jugador
        PlayerDTO player = playerService.findByUsername(username);
        if (player == null) {
            // Si el jugador no existe, redirigimos a la búsqueda
            model.addAttribute("error", "Jugador no encontrado: " + username);
            return "player/busqueda";
        }
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        // 2. Buscar estadísticas con control de error
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(username);
        } catch (Exception e) {
            // Si el servicio lanza error, devolvemos un DTO vacío
            stats = new PlayerStatsDTO();
        }

        // 3. Estado de participación
        ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(username);
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();

        // 4. Agregar al modelo
        model.addAttribute("player", player);
        model.addAttribute("stats", stats);
        model.addAttribute("estadoParticipacion", estado);
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        return "player/player-stats";
    }

}
