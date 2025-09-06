package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.dto.TeamDTO;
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
        var encuentroActual = matchService.verEncuentroActual();
        if (encuentroActual == null) return "redirect:/?sinEncuentro";

        // Datos del encuentro
        MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(encuentroActual.getId());
        model.addAttribute("encuentro", encuentro);

        // Equipos con jugadores y observaciones
        List<TeamDTO> equipos = matchService.obtenerEquiposDelEncuentroActualConJugadores();
        model.addAttribute("equipos", equipos);

        // Estadísticas totales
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

        // Máximos goleador y asistidor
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

        // Seguridad
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.isAuthenticated() &&
                !auth.getPrincipal().equals("anonymousUser") &&
                auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);

        // Posiciones disponibles
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        // Totales pre-calculados
        int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
        int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);

        model.addAttribute("volverUrl", "/web/public/encuentros/actual");
        return "public/verDetalleEncuentroActual";
    }
}
