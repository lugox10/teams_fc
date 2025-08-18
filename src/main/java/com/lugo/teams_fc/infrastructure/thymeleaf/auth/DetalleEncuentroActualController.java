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

    // Constantes de atributos y rutas
    private static final String MODEL_SIN_ENCUENTRO = "sinEncuentro";
    private static final String MODEL_ENCUENTRO = "encuentro";
    private static final String MODEL_FOTO_CANCHA = "fotoCanchapath";
    private static final String MODEL_JUGADORES_POR_EQUIPO = "jugadoresPorEquipo";
    private static final String MODEL_NOMBRE_EQUIPO_A = "nombreEquipoA";
    private static final String MODEL_NOMBRE_EQUIPO_B = "nombreEquipoB";
    private static final String MODEL_GOLES_EQUIPO_A = "golesEquipoA";
    private static final String MODEL_GOLES_EQUIPO_B = "golesEquipoB";
    private static final String MODEL_TOTAL_GOLES = "totalGoles";
    private static final String MODEL_TOTAL_ASISTENCIAS = "totalAsistencias";
    private static final String MODEL_MAX_GOLEADOR = "maxGoleador";
    private static final String MODEL_MAX_ASISTIDOR = "maxAsistidor";
    private static final String MODEL_IS_ADMIN = "isAdmin";
    private static final String MODEL_POSICIONES_DISPONIBLES = "posicionesDisponibles";
    private static final String MODEL_TOTAL_CUPOS = "totalCupos";
    private static final String MODEL_TOTAL_OCUPADOS = "totalOcupados";

    private static final String MENSAJE_SIN_ENCUENTRO = "⚠️ No hay encuentros activos en este momento";
    private static final String RUTA_IMAGEN_DEFAULT = "/images/cancha-default.jpg";
    private static final String RUTA_UPLOADS = "/uploads/";

    private final MatchService matchService;
    private final ParticipationService participationService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(Model model) {
        SeeCurrentMeetingDTO encuentroDTO = matchService.verEncuentroActual();
        boolean sinEncuentro = encuentroDTO == null || encuentroDTO.isSinEncuentro();

        model.addAttribute(MODEL_SIN_ENCUENTRO, sinEncuentro);
        model.addAttribute(MODEL_FOTO_CANCHA, obtenerRutaFoto(encuentroDTO));

        if (!sinEncuentro && encuentroDTO.getId() != null) {
            cargarDatosEncuentro(model, encuentroDTO);
        } else {
            model.addAttribute("mensaje", MENSAJE_SIN_ENCUENTRO);
        }

        configurarRoles(model);
        configurarPosiciones(model);

        return "public/verDetalleEncuentroActual";
    }

    // Devuelve la ruta de la foto, default si no hay encuentro o foto
    private String obtenerRutaFoto(SeeCurrentMeetingDTO encuentroDTO) {
        if (encuentroDTO == null || encuentroDTO.isSinEncuentro() || encuentroDTO.getFotoCancha() == null) {
            return RUTA_IMAGEN_DEFAULT;
        }
        return RUTA_UPLOADS + encuentroDTO.getFotoCancha();
    }

    // Carga todos los atributos del encuentro en el modelo
    private void cargarDatosEncuentro(Model model, SeeCurrentMeetingDTO encuentroDTO) {
        MatchDetalleDTO detalle = matchService.obtenerDetalleDelEncuentro(encuentroDTO.getId());
        model.addAttribute(MODEL_ENCUENTRO, detalle);

        Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo = mapearJugadoresPorEquipo(detalle);
        model.addAttribute(MODEL_JUGADORES_POR_EQUIPO, jugadoresPorEquipo);

        calcularEstadisticas(model, jugadoresPorEquipo);
    }

    private Map<String, List<ParticipationPlayerDTO>> mapearJugadoresPorEquipo(MatchDetalleDTO encuentro) {
        return Optional.ofNullable(encuentro.getJugadores())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        p -> Optional.ofNullable(p.getNombreEquipo()).orElse("Sin equipo"),
                        Collectors.toList()
                ));
    }

    private void calcularEstadisticas(Model model, Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo) {
        if (jugadoresPorEquipo.isEmpty()) return;

        String nombreEquipoA = jugadoresPorEquipo.keySet().stream().findFirst().orElse("Equipo A");
        String nombreEquipoB = jugadoresPorEquipo.keySet().stream().skip(1).findFirst().orElse("Equipo B");
        model.addAttribute(MODEL_NOMBRE_EQUIPO_A, nombreEquipoA);
        model.addAttribute(MODEL_NOMBRE_EQUIPO_B, nombreEquipoB);

        int golesEquipoA = jugadoresPorEquipo.getOrDefault(nombreEquipoA, List.of())
                .stream().filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum();
        int golesEquipoB = jugadoresPorEquipo.getOrDefault(nombreEquipoB, List.of())
                .stream().filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum();
        model.addAttribute(MODEL_GOLES_EQUIPO_A, golesEquipoA);
        model.addAttribute(MODEL_GOLES_EQUIPO_B, golesEquipoB);

        int totalGoles = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum();
        int totalAsistencias = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .filter(j -> j.getAsistencias() != null)
                .mapToInt(ParticipationPlayerDTO::getAsistencias).sum();
        model.addAttribute(MODEL_TOTAL_GOLES, totalGoles);
        model.addAttribute(MODEL_TOTAL_ASISTENCIAS, totalAsistencias);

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
        model.addAttribute(MODEL_MAX_GOLEADOR, maxGoleador);
        model.addAttribute(MODEL_MAX_ASISTIDOR, maxAsistidor);
    }

    private void configurarRoles(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null &&
                auth.isAuthenticated() &&
                !auth.getPrincipal().equals("anonymousUser") &&
                auth.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute(MODEL_IS_ADMIN, isAdmin);
    }

    private void configurarPosiciones(Model model) {
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
        model.addAttribute(MODEL_POSICIONES_DISPONIBLES, posicionesDisponibles);

        int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
        int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
        model.addAttribute(MODEL_TOTAL_CUPOS, totalCupos);
        model.addAttribute(MODEL_TOTAL_OCUPADOS, totalOcupados);
    }
}