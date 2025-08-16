package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/web/public")
public class DetalleEncuentroActualController {

    private static final Logger logger = LoggerFactory.getLogger(DetalleEncuentroActualController.class);

    private final MatchService matchService;
    private final ParticipationService participationService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(Model model) {
        try {
            SeeCurrentMeetingDTO encuentroDTO = matchService.verEncuentroActual();

            // Caso 1: No hay encuentro activo
            if (encuentroDTO.isSinEncuentro()) {
                model.addAttribute("sinEncuentro", true);
                model.addAttribute("mensaje", "⚠️ No hay encuentros activos en este momento");

                // Foto por defecto
                model.addAttribute("fotoCanchapath", "/images/cancha-default.jpg");

                configurarRoles(model);
                configurarPosiciones(model);
                return "public/verDetalleEncuentroActual";
            }

            // Caso 2: Hay encuentro activo
            try {
                Long id = encuentroDTO.getId();
                MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(id);
                model.addAttribute("encuentro", encuentro);

                // Foto cancha (subida o por defecto)
                String fotoCanchapath = (encuentroDTO.getFotoCancha() != null && !encuentroDTO.getFotoCancha().isEmpty())
                        ? "/uploads/" + encuentroDTO.getFotoCancha()
                        : "/images/cancha-default.jpg";
                model.addAttribute("fotoCanchapath", fotoCanchapath);

                // Jugadores por equipo
                Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo = encuentro.getJugadores().stream()
                        .collect(Collectors.groupingBy(ParticipationPlayerDTO::getNombreEquipo));
                model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);

                // Estadísticas
                calcularEstadisticas(model, jugadoresPorEquipo);

            } catch (ResponseStatusException ex) {
                // ⚠️ Si el servicio lanza 404, lo mostramos como "sin encuentro"
                model.addAttribute("sinEncuentro", true);
                model.addAttribute("mensaje", "⚠️ No hay encuentros activos en este momento");
                model.addAttribute("fotoCanchapath", "/images/cancha-default.jpg");
            }

            configurarRoles(model);
            configurarPosiciones(model);

            return "public/verDetalleEncuentroActual";

        } catch (Exception e) {
            logger.error("Error al cargar el encuentro actual", e);
            model.addAttribute("error", "Ocurrió un error al cargar el encuentro");
            return "error";
        }
    }

    private void calcularEstadisticas(Model model, Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo) {
        if (jugadoresPorEquipo.isEmpty()) return;

        // Nombres de equipos
        String nombreEquipoA = jugadoresPorEquipo.keySet().stream().findFirst().orElse("Equipo A");
        String nombreEquipoB = jugadoresPorEquipo.keySet().stream().skip(1).findFirst().orElse("Equipo B");
        model.addAttribute("nombreEquipoA", nombreEquipoA);
        model.addAttribute("nombreEquipoB", nombreEquipoB);

        // Goles por equipo
        int golesEquipoA = jugadoresPorEquipo.getOrDefault(nombreEquipoA, List.of()).stream()
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();
        int golesEquipoB = jugadoresPorEquipo.getOrDefault(nombreEquipoB, List.of()).stream()
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();
        model.addAttribute("golesEquipoA", golesEquipoA);
        model.addAttribute("golesEquipoB", golesEquipoB);

        // Totales
        int totalGoles = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();
        int totalAsistencias = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getAsistencias() != null)
                .mapToInt(ParticipationPlayerDTO::getAsistencias)
                .sum();
        model.addAttribute("totalGoles", totalGoles);
        model.addAttribute("totalAsistencias", totalAsistencias);

        // Máximos
        ParticipationPlayerDTO maxGoleador = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getGolesMarcados() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                .orElse(null);
        ParticipationPlayerDTO maxAsistidor = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getAsistencias() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                .orElse(null);
        model.addAttribute("maxGoleador", maxGoleador);
        model.addAttribute("maxAsistidor", maxAsistidor);
    }

    private void configurarRoles(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null &&
                auth.isAuthenticated() &&
                !auth.getPrincipal().equals("anonymousUser") &&
                auth.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
    }

    private void configurarPosiciones(Model model) {
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        int totalCupos = posicionesDisponibles.stream()
                .mapToInt(PositionDisponibilidadDTO::getTotal)
                .sum();
        int totalOcupados = posicionesDisponibles.stream()
                .mapToInt(PositionDisponibilidadDTO::getOcupados)
                .sum();
        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);
    }
}
