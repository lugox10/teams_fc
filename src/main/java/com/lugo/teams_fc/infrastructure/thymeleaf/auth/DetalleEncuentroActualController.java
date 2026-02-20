package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.domain.model.Match;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;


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
        try {
            SeeCurrentMeetingDTO encuentroActual = matchService.verEncuentroActual(); // puede lanzar 404 si no existe

            // Si llegamos aquí, hay encuentro activo
            MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(encuentroActual.getId());
            model.addAttribute("encuentro", encuentro);

            List<TeamDTO> equipos = matchService.obtenerEquiposDelEncuentroActualConJugadores();
            model.addAttribute("equipos", equipos);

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
                    .filter(j -> j.getGolesMarcados() != null && j.getGolesMarcados() > 0)
                    .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                    .orElse(null);
            ParticipationPlayerDTO maxAsistidor = encuentro.getJugadores().stream()
                    .filter(j -> j.getAsistencias() != null && j.getAsistencias() > 0)
                    .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                    .orElse(null);
            model.addAttribute("maxGoleador", maxGoleador);
            model.addAttribute("maxAsistidor", maxAsistidor);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAdmin = auth != null && auth.isAuthenticated() &&
                    !auth.getPrincipal().equals("anonymousUser") &&
                    auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            model.addAttribute("isAdmin", isAdmin);

            List<PositionDisponibilidadDTO> posicionesDisponibles =
                    participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            model.addAttribute("posicionesDisponibles", posicionesDisponibles);

            int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
            int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
            model.addAttribute("totalCupos", totalCupos);
            model.addAttribute("totalOcupados", totalOcupados);

            model.addAttribute("volverUrl", "/web/public/encuentros/actual");
            return "public/verDetalleEncuentroActual";

        } catch (ResponseStatusException ex) {
            // No hay encuentro activo → redirigir al home con un parámetro para mostrar mensaje
            return "redirect:/?sinEncuentro";
        }
    }

    @GetMapping("/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        if (desde != null && hasta != null) {
            // Aquí llamamos al método nuevo que trae participaciones y calcula stats in-memory
            List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechasConParticipaciones(desde, hasta);
            model.addAttribute("encuentros", encuentros);
        }

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "public/encuentros/busqueda-entre-fechas";
    }

}
