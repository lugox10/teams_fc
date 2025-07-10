package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.service.MatchService;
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

    public DetalleEncuentroActualController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/encuentro/actual")
    public String verDetalleDelEncuentroActual(Model model) {
        Long id = matchService.verEncuentroActual().getId();
        MatchDetalleDTO encuentro = matchService.obtenerDetalleDelEncuentro(id);
        model.addAttribute("encuentro", encuentro);

        Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo =
                encuentro.getJugadores().stream()
                        .collect(Collectors.groupingBy(ParticipationPlayerDTO::getNombreEquipo));

        model.addAttribute("jugadoresPorEquipo", jugadoresPorEquipo);


// Estadísticas seguras
        int totalGoles = encuentro.getJugadores().stream()
                .filter(j -> j.getGolesMarcados() != null)
                .mapToInt(ParticipationPlayerDTO::getGolesMarcados)
                .sum();

        int totalAsistencias = encuentro.getJugadores().stream()
                .filter(j -> j.getAsistencias() != null)
                .mapToInt(ParticipationPlayerDTO::getAsistencias)
                .sum();

        ParticipationPlayerDTO maxGoleador = encuentro.getJugadores().stream()
                .filter(j -> j.getGolesMarcados() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getGolesMarcados))
                .orElse(null);

        ParticipationPlayerDTO maxAsistidor = encuentro.getJugadores().stream()
                .filter(j -> j.getAsistencias() != null)
                .max(Comparator.comparingInt(ParticipationPlayerDTO::getAsistencias))
                .orElse(null);



        model.addAttribute("totalGoles", totalGoles);
        model.addAttribute("totalAsistencias", totalAsistencias);
        model.addAttribute("maxGoleador", maxGoleador);
        model.addAttribute("maxAsistidor", maxAsistidor);

        // Seguridad
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            model.addAttribute("username", auth.getName());
            model.addAttribute("isAdmin", auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        } else {
            model.addAttribute("username", null);
            model.addAttribute("isAdmin", false);
        }

        return "public/verDetalleEncuentroActual";
    }
}
