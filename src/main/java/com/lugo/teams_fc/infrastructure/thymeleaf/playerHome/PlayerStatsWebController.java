    package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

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
                    // registrá para debugging
                    LoggerFactory.getLogger(getClass()).warn("Error buscando players con query '{}': {}", query, e.getMessage());
                    resultados = List.of();
                }
            }

            model.addAttribute("resultados", resultados);
            model.addAttribute("query", query);

            // si hay exactamente un resultado -> ir directo a sus stats (siempre que username no sea null)
            if (resultados.size() == 1 && resultados.get(0) != null && resultados.get(0).getUserName() != null) {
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
        @GetMapping("/{usernName}")
        public String verEstadisticasJugador(@PathVariable String userName,
                                             Authentication auth,
                                             Model model) {
            // 1. Buscar jugador
            PlayerDTO player = playerService.findByUsername(userName);
            if (player == null) {
                model.addAttribute("error", "Jugador no encontrado: " + userName);
                model.addAttribute("resultados", List.of());
                model.addAttribute("query", userName);
                return "player/busqueda";
            }
            if (player.getPersonalData() == null) {
                player.setPersonalData(new PersonalDataDTO());
            }

            // 2. Buscar estadísticas con control de error
            PlayerStatsDTO stats;
            try {
                stats = statsService.obtenerStatsPorUsername(userName);
                if (stats == null) stats = new PlayerStatsDTO();
            } catch (Exception e) {
                // loguear si tenés logger
                stats = new PlayerStatsDTO();
            }

            // 3. Estado de participación (protegido)
            ParticipationStatusDTO estado = new ParticipationStatusDTO();
            try {
                ParticipationStatusDTO tmp = participationService.obtenerEstadoDetalladoParticipacion(userName);
                if (tmp != null) estado = tmp;
            } catch (Exception e) {
                // log.warn("No se pudo obtener estadoParticipacion para {}: {}", username, e.getMessage());
                estado = new ParticipationStatusDTO(); // valores por defecto (confirmado=false)
            }

            List<PositionDisponibilidadDTO> posicionesDisponibles = Collections.emptyList();
            try {
                List<PositionDisponibilidadDTO> tmp = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
                if (tmp != null) posicionesDisponibles = tmp;
            } catch (Exception e) {
                // log.warn("No se pudo obtener posicionesDisponibles: {}", e.getMessage());
                posicionesDisponibles = Collections.emptyList();
            }

            // 4. Agregar al modelo
            model.addAttribute("player", player);
            model.addAttribute("stats", stats);
            model.addAttribute("estadoParticipacion", estado);
            model.addAttribute("posicionesDisponibles", posicionesDisponibles);

            return "player/player-stats";
        }


    }
