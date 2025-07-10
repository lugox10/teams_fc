package com.lugo.teams_fc.infrastructure.controller.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
@RequestMapping("/web/admin")
public class AdminHomeController {

    private final MatchService matchService;
    private final ParticipationService participationService;

    public AdminHomeController(MatchService matchService,
                               ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }

    @GetMapping("/")
    public String homeAdmin(@AuthenticationPrincipal UserDetails user, Model model) {
        // Nombre de usuario
        model.addAttribute("username", user.getUsername());

        // Intentamos cargar el encuentro actual
        try {
            SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
            List<PositionDisponibilidadDTO> posiciones =
                    participationService.obtenerPosicionesDisponiblesDelEncuentroActual();

            model.addAttribute("encuentro", encuentro);
            model.addAttribute("posiciones", posiciones);
        } catch (ResponseStatusException ex) {
            // No hay encuentro programado
            model.addAttribute("encuentro", null);
            model.addAttribute("posiciones", List.of());
        }

        return "admin/homeAdmin";
    }
}
