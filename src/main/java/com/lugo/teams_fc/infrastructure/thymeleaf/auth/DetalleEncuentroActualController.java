package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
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
    public String verDetalleDelEncuentroActual(Model model) {
        SeeCurrentMeetingDTO encuentroDTO = matchService.verEncuentroActual();

        boolean sinEncuentro = encuentroDTO == null;
        model.addAttribute("sinEncuentro", sinEncuentro);
        model.addAttribute("fotoCanchapath", obtenerRutaFoto(encuentroDTO));

        if (!sinEncuentro) {
            model.addAttribute("encuentro", encuentroDTO);
            cargarDatosEncuentro(model, encuentroDTO);
        } else {
            model.addAttribute("mensaje", "⚠️ No hay encuentros activos en este momento");
        }

        configurarRoles(model);
        configurarPosiciones(model);

        return "public/verDetalleEncuentroActual";
    }


    private String obtenerRutaFoto(SeeCurrentMeetingDTO encuentroDTO) {
        if (encuentroDTO == null || encuentroDTO.getFotoCancha() == null || encuentroDTO.getFotoCancha().isBlank()) {
            return RUTA_IMAGEN_DEFAULT;
        }
        return RUTA_UPLOADS + encuentroDTO.getFotoCancha();
    }

    private void cargarDatosEncuentro(Model model, SeeCurrentMeetingDTO encuentroDTO) {
        // Mapear jugadores por equipo usando la estructura de SeeCurrentMeetingDTO
        Map<String, List<SeeCurrentMeetingDTO.JugadorDTO>> jugadoresPorEquipo = new HashMap<>();

        if (encuentroDTO.getEquipos() != null) {
            encuentroDTO.getEquipos().forEach(equipo -> {
                if (equipo.getJugadores() != null) {
                    jugadoresPorEquipo.put(equipo.getNombre(), equipo.getJugadores());
                }
            });
        }

        model.addAttribute("encuentro", encuentroDTO);
        model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);

        // Estadísticas
        calcularEstadisticas(model, jugadoresPorEquipo);
    }

    private void calcularEstadisticas(Model model, Map<String, List<SeeCurrentMeetingDTO.JugadorDTO>> jugadoresPorEquipo) {
        if (jugadoresPorEquipo.isEmpty()) return;

        List<String> nombresEquipos = new ArrayList<>(jugadoresPorEquipo.keySet());
        String nombreEquipoA = nombresEquipos.size() > 0 ? nombresEquipos.get(0) : "Equipo A";
        String nombreEquipoB = nombresEquipos.size() > 1 ? nombresEquipos.get(1) : "Equipo B";

        model.addAttribute("nombreEquipoA", nombreEquipoA);
        model.addAttribute("nombreEquipoB", nombreEquipoB);

        int golesEquipoA = jugadoresPorEquipo.getOrDefault(nombreEquipoA, List.of()).stream()
                .mapToInt(j -> Optional.ofNullable(j.getGolesMarcados()).orElse(0))
                .sum();

        int golesEquipoB = jugadoresPorEquipo.getOrDefault(nombreEquipoB, List.of()).stream()
                .mapToInt(j -> Optional.ofNullable(j.getGolesMarcados()).orElse(0))
                .sum();

        model.addAttribute("golesEquipoA", golesEquipoA);
        model.addAttribute("golesEquipoB", golesEquipoB);

        int totalGoles = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .mapToInt(j -> Optional.ofNullable(j.getGolesMarcados()).orElse(0))
                .sum();

        int totalAsistencias = jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .mapToInt(j -> Optional.ofNullable(j.getAsistencias()).orElse(0))
                .sum();

        model.addAttribute("totalGoles", totalGoles);
        model.addAttribute("totalAsistencias", totalAsistencias);

        jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .max(Comparator.comparingInt(j -> Optional.ofNullable(j.getGolesMarcados()).orElse(0)))
                .ifPresent(max -> model.addAttribute("maxGoleador", max));

        jugadoresPorEquipo.values().stream()
                .flatMap(List::stream)
                .max(Comparator.comparingInt(j -> Optional.ofNullable(j.getAsistencias()).orElse(0)))
                .ifPresent(max -> model.addAttribute("maxAsistidor", max));
    }

    private void configurarRoles(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal())
                && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
    }

    private void configurarPosiciones(Model model) {
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();

        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
        int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();

        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);
    }
}
