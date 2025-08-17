package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import io.micrometer.common.lang.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;


@Controller
@RequestMapping("/web/public")
public class DetalleEncuentroActualController {

    private static final Logger logger = LoggerFactory.getLogger(DetalleEncuentroActualController.class);
    private static final String RUTA_IMAGEN_DEFAULT = "/images/cancha-default.jpg";
    private static final String RUTA_UPLOADS = "/uploads/";
    private static final String MENSAJE_SIN_ENCUENTRO = "⚠️ No hay encuentros activos en este momento";

    private final MatchService matchService;
    private final ParticipationService participationService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(@NonNull Model model) {
        try {
            SeeCurrentMeetingDTO encuentroDTO = obtenerEncuentroDTO();

            if (noHayEncuentroActivo(encuentroDTO)) {
                configurarVistaSinEncuentro(model);
                return "public/verDetalleEncuentroActual";
            }

            configurarVistaConEncuentro(model, encuentroDTO);
            return "public/verDetalleEncuentroActual";

        } catch (Exception e) {
            logger.error("Error al cargar el encuentro actual", e);
            model.addAttribute("error", "Ocurrió un error al cargar el encuentro");
            return "error";
        }
    }

    private SeeCurrentMeetingDTO obtenerEncuentroDTO() {
        try {
            SeeCurrentMeetingDTO dto = matchService.verEncuentroActual();
            return dto != null ? dto : crearDtoSinEncuentro();
        } catch (ResponseStatusException ex) {
            logger.info("No hay encuentro activo: {}", ex.getMessage());
            return crearDtoSinEncuentro();
        }
    }

    private SeeCurrentMeetingDTO crearDtoSinEncuentro() {
        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();
        dto.setSinEncuentro(true);
        return dto;
    }

    private boolean noHayEncuentroActivo(SeeCurrentMeetingDTO encuentroDTO) {
        return encuentroDTO == null || encuentroDTO.isSinEncuentro();
    }

    private void configurarVistaSinEncuentro(Model model) {
        model.addAttribute("sinEncuentro", true);
        model.addAttribute("mensaje", MENSAJE_SIN_ENCUENTRO);
        model.addAttribute("fotoCanchapath", RUTA_IMAGEN_DEFAULT);
        configurarRoles(model);
        configurarPosiciones(model);
    }

    private void configurarVistaConEncuentro(Model model, SeeCurrentMeetingDTO encuentroDTO) {
        if (encuentroDTO == null || encuentroDTO.getId() == null) {
            configurarVistaSinEncuentro(model);
            return;
        }

        MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(encuentroDTO.getId());
        model.addAttribute("encuentro", encuentro);
        model.addAttribute("fotoCanchapath", obtenerRutaFoto(encuentroDTO));

        Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo = mapearJugadoresPorEquipo(encuentro);
        model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);

        calcularEstadisticas(model, jugadoresPorEquipo);
        configurarRoles(model);
        configurarPosiciones(model);
    }

    private Map<String, List<ParticipationPlayerDTO>> mapearJugadoresPorEquipo(MatchDetalleDTO encuentro) {
        return Optional.ofNullable(encuentro.getJugadores())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(Objects ::nonNull)
                .collect(Collectors.groupingBy(
                        p -> Optional.ofNullable(p.getNombreEquipo()).orElse("Sin equipo"),
                        Collectors.toList()
                ));
    }

    private String obtenerRutaFoto(SeeCurrentMeetingDTO encuentroDTO) {
        return (encuentroDTO.getFotoCancha() != null && !encuentroDTO.getFotoCancha().isEmpty())
                ? RUTA_UPLOADS + encuentroDTO.getFotoCancha()
                : RUTA_IMAGEN_DEFAULT;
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
