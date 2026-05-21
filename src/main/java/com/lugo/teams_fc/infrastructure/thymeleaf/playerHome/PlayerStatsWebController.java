package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.services.MatchService;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.application.service.services.PlayerService;
import com.lugo.teams_fc.application.service.services.PlayerStatsService;
import com.lugo.teams_fc.application.service.storage.PaymentService;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/web/stats")
@RequiredArgsConstructor
public class PlayerStatsWebController {

    private final PlayerStatsService statsService;
    private final PlayerService playerService;
    private final ParticipationService participationService;
    private final PaymentService paymentService;
    private final MatchService matchService;
    private final UserLeagueRepository userLeagueRepository;
    private final ActiveLeagueService activeLeagueService;

    private static final Logger log = LoggerFactory.getLogger(PlayerStatsWebController.class);

    @GetMapping("/buscar")
    public String buscarStats(@RequestParam(name = "userName", required = false) String username,
                              Model model) {
        String query = (username != null) ? username.trim() : "";
        Long leagueId = activeLeagueService.getCurrentLeagueId(); // liga del usuario autenticado

        List<PlayerDTO> resultados = List.of();
        if (!query.isEmpty() && leagueId != null) {
            try {
                // Usar método optimizado con límite y filtro por liga
                resultados = playerService.searchByUsernameOrNameOrLastName(query, leagueId);
                if (resultados == null) resultados = List.of();
            } catch (Exception e) {
                log.warn("Error buscando players con query '{}': {}", query, e.getMessage());
                resultados = List.of();
            }
        }

        model.addAttribute("resultados", resultados);
        model.addAttribute("query", query);
        try {
            String resultadosJson = new ObjectMapper().writeValueAsString(resultados);
            model.addAttribute("resultadosJson", resultadosJson);
        } catch (Exception e) {
            model.addAttribute("resultadosJson", "[]");
        }

        if (resultados.size() == 1 && resultados.get(0).getUserName() != null) {
            return "redirect:/web/stats/" + resultados.get(0).getUserName();
        }

        return "player/buscador";
    }

    @GetMapping("/busqueda")
    public String mostrarBuscador(Model model) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (leagueId == null) {
            // Si el usuario no tiene liga, no mostrar lista
            model.addAttribute("jugadores", List.of());
        } else {
            // Obtener solo jugadores de su liga, con límite para evitar sobrecarga
            List<PlayerDTO> jugadores = playerService.findTop20ByLeagueId(leagueId);
            model.addAttribute("jugadores", jugadores);
        }
        return "player/buscador";
    }

    @GetMapping("/ranking/goleadores")
    public String rankingGoleadores(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorGoles()); // filtrado por liga
        return "player/ranking-goleadores";
    }

    @GetMapping("/ranking/asistencias")
    public String rankingAsistencias(Model model) {
        model.addAttribute("ranking", statsService.obtenerRankingPorAsistencias()); // filtrado por liga
        return "player/ranking-asistencias";
    }

    @GetMapping("/{userName}")
    public String verEstadisticasJugador(@PathVariable("userName") String userName,
                                         Authentication auth,
                                         Model model) {
        // 1) Buscar jugador
        PlayerDTO player = playerService.findByUsername(userName);
        if (player == null) {
            model.addAttribute("error", "Jugador no encontrado: " + userName);
            model.addAttribute("resultados", List.of());
            model.addAttribute("query", userName);
            return "player/buscador";
        }

        // 2) Obtener la liga del jugador (desde user_leagues)
        Long ligaJugador = userLeagueRepository.findByPlayerId(player.getId())
                .stream()
                .findFirst()
                .map(ul -> ul.getLeague().getId())
                .orElse(null);
        if (ligaJugador == null) {
            model.addAttribute("error", "El jugador no pertenece a ninguna liga.");
            return "player/buscador";
        }

        // 3) Verificar permisos
        Long ligaUsuario = activeLeagueService.getCurrentLeagueId();
        boolean mismoUsuario = auth != null && auth.getName() != null && auth.getName().equalsIgnoreCase(userName);
        boolean mismaLiga = ligaUsuario != null && ligaUsuario.equals(ligaJugador);
        boolean esAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!mismoUsuario && !mismaLiga && !esAdmin) {
            model.addAttribute("error", "No tienes permiso para ver las estadísticas de este jugador.");
            return "player/buscador";
        }

        // 4) Datos personales por defecto
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        // 5) Stats
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(userName);
        } catch (Exception e) {
            log.warn("Error obteniendo stats para {}: {}", userName, e.getMessage());
            stats = new PlayerStatsDTO();
        }

        // ========== CAMBIO: usar leagueId en estado de participación ==========
        ParticipationStatusDTO estadoParticipacion;
        Long encuentroId = null;
        try {
            // Antes: participationService.obtenerEstadoDetalladoParticipacion(userName)
            estadoParticipacion = participationService.obtenerEstadoDetalladoParticipacion(userName, ligaJugador);
            if (estadoParticipacion == null) {
                estadoParticipacion = ParticipationStatusDTO.builder()
                        .confirmado(false)
                        .encuentroId(null)
                        .jornada(null)
                        .fecha(null)
                        .hora(null)
                        .pagoInmediato(false)
                        .pagaraDespues(false)
                        .confirmadoPorAdmin(false)
                        .cancelada(false)
                        .build();
            }
            encuentroId = estadoParticipacion.getEncuentroId();
        } catch (ResponseStatusException rse) {
            estadoParticipacion = ParticipationStatusDTO.builder().confirmado(false).build();
        } catch (Exception e) {
            estadoParticipacion = ParticipationStatusDTO.builder().confirmado(false).build();
        }

        // ========== CAMBIO: usar leagueId en participación actual ==========
        ParticipationPlayerDTO participationPlayer = null;
        try {
            // Antes: participationService.obtenerParticipacionActualDTO(userName)
            Optional<ParticipationPlayerDTO> optPart = participationService.obtenerParticipacionActualDTO(userName, ligaJugador);
            if (optPart.isPresent()) {
                participationPlayer = optPart.get();
            }
        } catch (Exception e) {
            log.warn("Error obteniendo ParticipationPlayerDTO para {}: {}", userName, e.getMessage());
        }
        if (participationPlayer == null && estadoParticipacion != null && estadoParticipacion.isConfirmado()) {
            participationPlayer = ParticipationPlayerDTO.builder()
                    .jugadorId(player.getId())
                    .userName(player.getUserName())
                    .nombreJugador((player.getName() == null ? "" : player.getName()) + " " + (player.getLastName() == null ? "" : player.getLastName()))
                    .asistenciaConfirmada(true)
                    .cancelada(estadoParticipacion.isCancelada())
                    .equipo(estadoParticipacion.getEquipo())
                    .equipoNombre(estadoParticipacion.getEquipo())
                    .encuentroId(estadoParticipacion.getEncuentroId())
                    .jornada(estadoParticipacion.getJornada())
                    .fecha(estadoParticipacion.getFecha() != null ? estadoParticipacion.getFecha().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : null)
                    .pagoInmediato(estadoParticipacion.isPagoInmediato())
                    .pagaraDespues(estadoParticipacion.isPagaraDespues())
                    .confirmadoPorAdmin(estadoParticipacion.isConfirmadoPorAdmin())
                    .posicionNombre(estadoParticipacion.getPosicion() != null ? estadoParticipacion.getPosicion().name() : null)
                    .posicion(estadoParticipacion.getPosicion())
                    .build();
        }

        // 8) Estado de pago (no depende de la liga, pero usa el encuentroId obtenido)
        MatchPaymentDTO.PlayerPaymentDTO estadoPago = null;
        if (encuentroId != null) {
            try {
                MatchPaymentDTO matchPayment = paymentService.getPaymentStatus(encuentroId);
                if (matchPayment != null && matchPayment.getJugadores() != null) {
                    estadoPago = matchPayment.getJugadores().stream()
                            .filter(p -> p.getUserName() != null && p.getUserName().equalsIgnoreCase(userName))
                            .findFirst()
                            .orElse(null);
                }
            } catch (Exception e) {
                log.warn("No se pudo obtener estado de pago para {}: {}", userName, e.getMessage());
            }
        }

        // ========== NUEVO: usar leagueId para saber si hay encuentro activo y posiciones ==========
        boolean hasActiveMatch = participationService.hayEncuentroActivo(ligaJugador);
        List<PositionDisponibilidadDTO> posicionesDisponibles;
        try {
            posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual(ligaJugador);
            if (posicionesDisponibles == null) posicionesDisponibles = Collections.emptyList();
        } catch (Exception e) {
            posicionesDisponibles = Collections.emptyList();
        }

        // Agregar atributos al modelo
        model.addAttribute("player", player);
        model.addAttribute("stats", stats);
        model.addAttribute("estadoParticipacion", estadoParticipacion);
        model.addAttribute("participationPlayer", participationPlayer);
        model.addAttribute("estadoPago", estadoPago);
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);
        model.addAttribute("participacion", new ParticipationConfirmationDTO());
        model.addAttribute("nombreJornada", estadoParticipacion != null ? estadoParticipacion.getJornada() : null);
        model.addAttribute("hasActiveMatch", hasActiveMatch);
        model.addAttribute("leagueId", ligaJugador);

        return "player/player-stats";
    }
}