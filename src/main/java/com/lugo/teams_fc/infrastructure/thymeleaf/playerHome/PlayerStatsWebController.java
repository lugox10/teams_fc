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
    public String buscarStats(@RequestParam(name = "username") String username, Model model) {
        List<PlayerDTO> resultados = playerService.searchByUsernameOrNameOrLastName(username);

        if (resultados.size() == 1) {
            return "redirect:/web/stats/" + resultados.get(0).getUserName();
        } else {
            model.addAttribute("resultados", resultados);
            model.addAttribute("query", username);
            return "player/busqueda"; // vista para múltiples resultados
        }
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
        // 1) Recuperar estadísticas
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(username);
        } catch (Exception e) {
            stats = new PlayerStatsDTO();
            model.addAttribute("error", "No se encontraron estadísticas para “" + username + "”.");
        }
        model.addAttribute("stats", stats);

        // 2) Recuperar datos del jugador
        PlayerDTO player;
        try {
            player = playerService.findByUsername(username);
        } catch (Exception e) {
            return "redirect:/web/player/home";
        }

        // 🔐 Evitar nullPointer en vista: aseguramos que personalData nunca sea null
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        model.addAttribute("player", player);
        return "player/player-stats";
    }


}
