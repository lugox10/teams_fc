package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;

import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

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

    private static final Logger log = LoggerFactory.getLogger(PlayerStatsWebController.class);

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
                log.warn("Error buscando players con query '{}': {}", query, e.getMessage());
                resultados = List.of();
            }
        }

        model.addAttribute("resultados", resultados);
        model.addAttribute("query", query);

        // serializar para JS (si necesitás)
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
        // Buscar jugador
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

        // Stats
        PlayerStatsDTO stats;
        try {
            stats = statsService.obtenerStatsPorUsername(userName);
            if (stats == null) stats = new PlayerStatsDTO();
        } catch (Exception e) {
            log.warn("Error obteniendo stats para {}: {}", userName, e.getMessage());
            stats = new PlayerStatsDTO();
        }

        // Estado de participación (encuentro actual)
        ParticipationStatusDTO estado = new ParticipationStatusDTO();
        try {
            ParticipationStatusDTO tmp = participationService.obtenerEstadoDetalladoParticipacion(userName);
            if (tmp != null) estado = tmp;
        } catch (Exception e) {
            log.warn("Error obteniendo estado de participación para {}: {}", userName, e.getMessage());
            estado = new ParticipationStatusDTO();
        }

        // Posiciones disponibles (para el formulario admin de confirmación)
        List<PositionDisponibilidadDTO> posicionesDisponibles;
        try {
            posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            if (posicionesDisponibles == null) posicionesDisponibles = Collections.emptyList();
        } catch (Exception e) {
            log.warn("Error obteniendo posiciones disponibles: {}", e.getMessage());
            posicionesDisponibles = Collections.emptyList();
        }

        // Estado de pago (si hay encuentro y existe paymentService)
        Object estadoPago = null; // puede ser MatchPaymentDTO.PlayerPaymentDTO (o null)
        try {
            if (estado != null && estado.getEncuentroId() != null) {
                Long encuentroId = estado.getEncuentroId();
                // Obtenemos DTO de pagos del encuentro
                MatchPaymentDTO matchPayment = paymentService.getPaymentStatus(encuentroId);
                if (matchPayment != null && matchPayment.getJugadores() != null) {
                    Optional<MatchPaymentDTO.PlayerPaymentDTO> opt = matchPayment.getJugadores().stream()
                            .filter(p -> p.getUserName() != null && p.getUserName().equalsIgnoreCase(userName))
                            .findFirst();
                    if (opt.isPresent()) {
                        estadoPago = opt.get();
                    }
                }
            }
        } catch (Exception e) {
            // no queremos romper la vista si el servicio de pagos falla
            log.warn("No se pudo obtener estado de pago para {}: {}", userName, e.getMessage());
            estadoPago = null;
        }

        // Agregar al modelo
        model.addAttribute("player", player);
        model.addAttribute("stats", stats);
        model.addAttribute("estadoParticipacion", estado);
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);
        model.addAttribute("estadoPago", estadoPago);
        model.addAttribute("participacion", new ParticipationConfirmationDTO());

        return "player/player-stats";
    }
}
