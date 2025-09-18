package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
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

    private static final Logger log = LoggerFactory.getLogger(PlayerStatsWebController.class);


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

    // dentro de PlayerStatsWebController (asegúrate de tener paymentService en el constructor)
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
        if (player.getPersonalData() == null) {
            player.setPersonalData(new com.lugo.teams_fc.application.dto.PersonalDataDTO());
        }

        // 2) Stats
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(userName);
            if (stats == null) stats = new PlayerStatsDTO();
        } catch (Exception e) {
            log.warn("Error obteniendo stats para {}: {}", userName, e.getMessage());
            stats = new PlayerStatsDTO();
        }

        // 3) Estado de participación consolidado (match + flags)
        ParticipationStatusDTO estadoParticipacion;
        Long encuentroId = null;
        try {
            estadoParticipacion = participationService.obtenerEstadoDetalladoParticipacion(userName);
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

            log.info("Estado participación: user={}, confirmado={}, equipo={}, posicion={}, encuentroId={}, pagoInmediato={}, pagaraDespues={}, confirmadoPorAdmin={}, cancelada={}",
                    userName,
                    estadoParticipacion.isConfirmado(),
                    estadoParticipacion.getEquipo(),
                    estadoParticipacion.getPosicion(),
                    estadoParticipacion.getEncuentroId(),
                    estadoParticipacion.isPagoInmediato(),
                    estadoParticipacion.isPagaraDespues(),
                    estadoParticipacion.isConfirmadoPorAdmin(),
                    estadoParticipacion.isCancelada()
            );
        } catch (ResponseStatusException rse) {
            log.info("No se pudo obtener estadoParticipacion para {}: {}", userName, rse.getReason());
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
        } catch (Exception e) {
            log.warn("Error al obtener estadoParticipacion para {}: {}", userName, e.getMessage());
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

        ParticipationPlayerDTO participationPlayer = null;
        try {
            Optional<ParticipationPlayerDTO> optPart = participationService.obtenerParticipacionActualDTO(userName);
            if (optPart.isPresent()) {
                participationPlayer = optPart.get();
            }
        } catch (Exception e) {
            log.warn("Error obteniendo ParticipationPlayerDTO para {}: {}", userName, e.getMessage());
        }
        // fallback: si no hay participationPlayer pero el estado consolidado dice confirmado -> crear DTO mínimo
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
            log.debug("Fallback participationPlayer creado desde estadoParticipacion para user={}", userName);
        }


        // 5) Estado de pago: consultamos paymentService SOLO si hay encuentro
        MatchPaymentDTO.PlayerPaymentDTO estadoPago = null;
        if (encuentroId != null) {
            try {
                MatchPaymentDTO matchPayment = paymentService.getPaymentStatus(encuentroId);
                if (matchPayment != null && matchPayment.getJugadores() != null) {
                    estadoPago = matchPayment.getJugadores().stream()
                            .filter(p -> p.getUserName() != null && p.getUserName().equalsIgnoreCase(userName))
                            .findFirst()
                            .orElse(null);
                    if (estadoPago != null) {
                        log.info("Estado pago para {}: inmediato={}, despues={}, confirmado={}",
                                userName, estadoPago.isPagoInmediato(), estadoPago.isPagaraDespues(), estadoPago.isConfirmadoPorAdmin());
                    }
                }
            } catch (Exception e) {
                log.warn("No se pudo obtener estado de pago para {}: {}", userName, e.getMessage());
            }
        }

        // 6) Posiciones disponibles (para admin form)
        List<PositionDisponibilidadDTO> posicionesDisponibles;
        try {
            posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            if (posicionesDisponibles == null) posicionesDisponibles = Collections.emptyList();
        } catch (Exception e) {
            log.debug("No hay encuentro activo o error obteniendo posiciones disponibles: {}", e.getMessage());
            posicionesDisponibles = Collections.emptyList();
        }

        // 7) Nombre de jornada (tomado del DTO consolidado si está)
        String nombreJornada = (estadoParticipacion != null) ? estadoParticipacion.getJornada() : null;

        // 8) Agregar al modelo (ahora tenemos 3 fuentes)
        model.addAttribute("player", player);
        model.addAttribute("stats", stats);
        model.addAttribute("estadoParticipacion", estadoParticipacion);
        model.addAttribute("participationPlayer", participationPlayer); // <-- fila real (si existe)
        model.addAttribute("estadoPago", estadoPago);
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);
        model.addAttribute("participacion", new ParticipationConfirmationDTO());
        model.addAttribute("nombreJornada", nombreJornada);

        // debug logs
        log.debug("Model payload: estadoParticipacion={}, participationPlayer={}, estadoPago={}",
                estadoParticipacion, participationPlayer, estadoPago);

        return "player/player-stats";
    }
}