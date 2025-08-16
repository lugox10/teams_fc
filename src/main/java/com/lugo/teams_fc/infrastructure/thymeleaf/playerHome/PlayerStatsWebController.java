package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import lombok.RequiredArgsConstructor;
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


    @GetMapping("/buscar")
    public String buscarStats(@RequestParam(name = "userName") String username, Model model) {
        // Evitar errores con nulos o strings vacíos
        if (username == null || username.trim().isEmpty()) {
            model.addAttribute("resultados", List.of());
            model.addAttribute("query", "");
            return "player/busqueda";
        }

        List<PlayerDTO> resultados;
        try {
            resultados = playerService.searchByUsernameOrNameOrLastName(username.trim());
        } catch (Exception e) {
            // Si algo falla en la búsqueda, devolvemos lista vacía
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
        List<PlayerDTO> jugadores = playerService.findAll(); // asumiendo que esto trae username, name, lastName
        model.addAttribute("jugadores", jugadores);
        return "player/buscador";
    }


    @GetMapping("/ranking/goleadores")
    public String rankingGoleadores(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorGoles());
        return "player/ranking-goleadores"; // -> src/main/resources/templates/stats/ranking-goleadores.html
    }

    @GetMapping("/ranking/asistencias")
    public String rankingAsistencias(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorAsistencias());
        return "player/ranking-asistencias"; // -> src/main/resources/templates/stats/ranking-asistencias.html
    }

    @GetMapping("/{username}")
    public String verEstadisticasJugador(@PathVariable String username, Model model) {

        // 1) Buscar jugador primero
        PlayerDTO player;
        try {
            player = playerService.findByUsername(username);
        } catch (Exception e) {
            model.addAttribute("error", "No se encontró ningún jugador con el username: " + username);
            return "player/player-stats"; // mostramos vista con mensaje pero sin stats
        }

        // 🔐 Evitar nullPointer en vista
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        // 2) Intentar cargar stats
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(username);
        } catch (Exception e) {
            stats = new PlayerStatsDTO();
            model.addAttribute("warning", "El jugador “" + username + "” aún no tiene estadísticas registradas.");
        }

        // 3) Cargar en modelo
        model.addAttribute("player", player);
        model.addAttribute("stats", stats);

        return "player/player-stats";
    }



}
