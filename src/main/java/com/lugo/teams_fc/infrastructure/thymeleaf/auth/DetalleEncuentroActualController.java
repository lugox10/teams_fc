package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/web/public")
public class DetalleEncuentroActualController {

    private final MatchService matchService;
    private final ParticipationService participationService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(Model model) {
        // 1) Datos del encuentro
        var encuentroActual = matchService.verEncuentroActual();
        if (encuentroActual == null) {
            return "redirect:/?sinEncuentro";
        }

        Long id = encuentroActual.getId();
        MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(id);
        model.addAttribute("encuentro", encuentro);

        // 2) Jugadores por equipo
        Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo =
                encuentro.getJugadores().stream()
                        .collect(Collectors.groupingBy(ParticipationPlayerDTO::getNombreEquipo));
        model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);

        // ⚽️ Agregado: Nombres de los equipos
        String nombreEquipoA = jugadoresPorEquipo.keySet ().stream ().findFirst ().orElse ("Equipo A");
        String nombreEquipoB = jugadoresPorEquipo.keySet ().stream ().skip (1).findFirst ().orElse ("Equipo B");
        model.addAttribute ("nombreEquipoA", nombreEquipoA);
        model.addAttribute ("nombreEquipoB", nombreEquipoB);

        // ⚽️ Agregado: Goles por equipo
        int golesEquipoA = jugadoresPorEquipo.getOrDefault (nombreEquipoA, List.of ()).stream ().filter (j -> j.getGolesMarcados () != null).mapToInt (ParticipationPlayerDTO :: getGolesMarcados).sum ();

        int golesEquipoB = jugadoresPorEquipo.getOrDefault (nombreEquipoB, List.of ()).stream ().filter (j -> j.getGolesMarcados () != null).mapToInt (ParticipationPlayerDTO :: getGolesMarcados).sum ();

        model.addAttribute ("golesEquipoA", golesEquipoA);
        model.addAttribute ("golesEquipoB", golesEquipoB);

        // 3) Estadísticas de goles y asistencias
        int totalGoles = encuentro.getJugadores().stream()
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();
        int totalAsistencias = encuentro.getJugadores().stream()
                .filter(j -> j.getAsistencias() != null)
                .mapToInt(ParticipationPlayerDTO::getAsistencias)
                .sum();
        model.addAttribute("totalGoles", totalGoles);
        model.addAttribute("totalAsistencias", totalAsistencias);

        ParticipationPlayerDTO maxGoleador = encuentro.getJugadores().stream()
                .filter(j -> j.getGolesMarcados() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                .orElse(null);
        ParticipationPlayerDTO maxAsistidor = encuentro.getJugadores().stream()
                .filter(j -> j.getAsistencias() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                .orElse(null);
        model.addAttribute("maxGoleador", maxGoleador);
        model.addAttribute("maxAsistidor", maxAsistidor);

        // 4) Seguridad (roles)
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null &&
                auth.isAuthenticated() &&
                !auth.getPrincipal().equals("anonymousUser") &&
                auth.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);

        // 5) Posiciones disponibles
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        // 6) Totales pre‐calculados para Thymeleaf
        int totalCupos = posicionesDisponibles.stream()
                .mapToInt(PositionDisponibilidadDTO::getTotal)
                .sum();
        int totalOcupados = posicionesDisponibles.stream()
                .mapToInt(PositionDisponibilidadDTO::getOcupados)
                .sum();
        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);
        model.addAttribute("volverUrl", "/web/public/encuentros/actual");
        return "public/verDetalleEncuentroActual";
    }
}
