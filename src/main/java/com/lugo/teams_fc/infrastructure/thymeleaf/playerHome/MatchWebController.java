package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.service.MatchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/web/player/match")
public class MatchWebController {

    private final MatchService matchService;

    public MatchWebController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleMatch(@PathVariable Long id, Model model) {
        model.addAttribute("detalle", matchService.obtenerDetalleDelEncuentro(id));
        return "player/detalle";
    }

    @GetMapping("/rango")
    public String listarMatchPorRangoFecha(@RequestParam String inicio, @RequestParam String fin, Model model) {
        model.addAttribute("lista", matchService.obtenerEncuentrosEntreFechas(LocalDate.parse(inicio), LocalDate.parse(fin)));
        return "player/lista";
    }
}
