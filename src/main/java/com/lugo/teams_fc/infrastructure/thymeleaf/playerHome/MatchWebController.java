package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchStatsDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.service.services.MatchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchResumenDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/web/player/match")
public class MatchWebController {

    private final MatchService matchService;
    private static final Logger log = LoggerFactory.getLogger(MatchWebController.class);
    public MatchWebController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleMatch(@PathVariable Long id, Model model) {
        MatchDetalleDTO detalle = matchService.obtenerDetalleDelEncuentro(id);
        model.addAttribute("detalle", detalle);

        MatchStatsDTO matchStats = matchService.calcularEstadisticas(id);
        if (matchStats == null) {
            matchStats = MatchStatsDTO.builder()
                    .totalGoles(0)
                    .totalAsistencias(0)
                    .goleadorUser(null).goleadorNombre(null).goleadorGoles(0)
                    .asistidorUser(null).asistidorNombre(null).asistidorAsistencias(0)
                    .build();
        }
        model.addAttribute("matchStats", matchStats);

        Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo = new LinkedHashMap<>();
        if (detalle.getJugadores() != null) {
            detalle.getJugadores().forEach(p -> {
                String equipoNombre = (p.getEquipoNombre() != null && !p.getEquipoNombre().isBlank())
                        ? p.getEquipoNombre()
                        : "Sin equipo";
                jugadoresPorEquipo.computeIfAbsent(equipoNombre, k -> new ArrayList<>()).add(p);
            });
        }
        model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);

        model.addAttribute("totalGoles", matchStats.getTotalGoles());
        model.addAttribute("totalAsistencias", matchStats.getTotalAsistencias());
        model.addAttribute("goleadorUser", matchStats.getGoleadorUser());
        model.addAttribute("goleadorNombre", matchStats.getGoleadorNombre());
        model.addAttribute("goleadorGoles", matchStats.getGoleadorGoles());
        model.addAttribute("asistidorUser", matchStats.getAsistidorUser());
        model.addAttribute("asistidorNombre", matchStats.getAsistidorNombre());
        model.addAttribute("asistidorAsistencias", matchStats.getAsistidorAsistencias());

        return "player/detalle";
    }



    @GetMapping("/rango")
    public String listarMatchPorRangoFecha(
            @RequestParam(required = false, name = "desde") String desde,
            @RequestParam(required = false, name = "hasta") String hasta,
            Model model) {

        if (desde == null || desde.isBlank() || hasta == null || hasta.isBlank()) {
            model.addAttribute("encuentros", List.of());
            return "player/lista";
        }

        LocalDate dDesde = LocalDate.parse(desde);
        LocalDate dHasta = LocalDate.parse(hasta);

        List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechas(dDesde, dHasta);

        model.addAttribute("encuentros", encuentros == null ? List.of() : encuentros);
        model.addAttribute("encuentrosDebug", encuentros == null ? List.of() : encuentros); // temporal
        return "player/lista";
    }

}
