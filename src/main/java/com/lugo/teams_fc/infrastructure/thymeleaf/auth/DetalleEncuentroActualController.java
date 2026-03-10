

package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/web/public")
public class DetalleEncuentroActualController {

    private final MatchService matchService;
    private final ParticipationService participationService;
    private final ActiveLeagueService activeLeagueService;

    public DetalleEncuentroActualController(MatchService matchService,
                                            ParticipationService participationService,
                                            ActiveLeagueService activeLeagueService) {
        this.matchService = matchService;
        this.participationService = participationService;
        this.activeLeagueService = activeLeagueService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(
            @RequestParam(required = false) Long ligaId,
            Model model) {
        try {
            SeeCurrentMeetingDTO encuentroActual;
            Long leagueId;

            if (ligaId != null) {
                // Visitante con liga específica
                encuentroActual = matchService.verEncuentroActualPorLiga(ligaId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No hay encuentro actual en esta liga"));
                leagueId = ligaId;
            } else {
                // Usuario autenticado (o liga por defecto)
                encuentroActual = matchService.verEncuentroActual();
                leagueId = activeLeagueService.getCurrentLeagueId();
            }

            // Obtener detalle del encuentro (usando el nuevo método que acepta leagueId)
            MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(encuentroActual.getId(), leagueId);
            model.addAttribute("encuentro", encuentro);

            // Obtener equipos con jugadores (versión con leagueId si es necesario)
            List<TeamDTO> equipos;
            if (ligaId != null) {
                equipos = matchService.obtenerEquiposDelEncuentroActualConJugadores(leagueId);
            } else {
                equipos = matchService.obtenerEquiposDelEncuentroActualConJugadores();
            }
            model.addAttribute("equipos", equipos);

            // Totales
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
                    .filter(j -> j.getGolesMarcados() != null && j.getGolesMarcados() > 0)
                    .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                    .orElse(null);
            ParticipationPlayerDTO maxAsistidor = encuentro.getJugadores().stream()
                    .filter(j -> j.getAsistencias() != null && j.getAsistencias() > 0)
                    .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                    .orElse(null);
            model.addAttribute("maxGoleador", maxGoleador);
            model.addAttribute("maxAsistidor", maxAsistidor);

            // Verificar si es admin (para mostrar opciones adicionales en la vista)
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAdmin = auth != null && auth.isAuthenticated() &&
                    !auth.getPrincipal().equals("anonymousUser") &&
                    auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            model.addAttribute("isAdmin", isAdmin);

            // Posiciones disponibles (versión con leagueId si es necesario)
            List<PositionDisponibilidadDTO> posicionesDisponibles;
            if (ligaId != null) {
                posicionesDisponibles = participationService.obtenerPosicionesDisponiblesParaLiga(leagueId);
            } else {
                posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            }
            model.addAttribute("posicionesDisponibles", posicionesDisponibles);

            int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
            int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
            model.addAttribute("totalCupos", totalCupos);
            model.addAttribute("totalOcupados", totalOcupados);

            // URL para volver
            model.addAttribute("volverUrl", "/web/home" + (ligaId != null ? "?ligaId=" + ligaId : ""));

            return "public/verDetalleEncuentroActual";

        } catch (ResponseStatusException ex) {
            return "redirect:/web/home?sinEncuentro" + (ligaId != null ? "&ligaId=" + ligaId : "");
        }
    }


    @GetMapping("/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long ligaId,
            Model model) {

        if (desde == null) {
            desde = LocalDate.now().minusDays(30);
        }
        if (hasta == null) {
            hasta = LocalDate.now();
        }

        List<MatchResumenDTO> encuentros;
        if (ligaId != null) {
            encuentros = matchService.obtenerEncuentrosEntreFechasConParticipaciones(desde, hasta, ligaId);
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAuthenticated = auth != null && auth.isAuthenticated()
                    && !"anonymousUser".equals(auth.getPrincipal());
            if (isAuthenticated) {
                encuentros = matchService.obtenerEncuentrosEntreFechasConParticipaciones(desde, hasta);
            } else {
                encuentros = Collections.emptyList();
            }
        }

        model.addAttribute("encuentros", encuentros);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("ligaId", ligaId);
        return "public/encuentros/busqueda-entre-fechas";
    }
}