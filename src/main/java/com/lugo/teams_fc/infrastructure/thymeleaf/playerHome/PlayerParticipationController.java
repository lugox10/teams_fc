package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/web/player/participacion")
public class PlayerParticipationController {

    private final ParticipationService participationService;

    public PlayerParticipationController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    @GetMapping("/estado")
    public String estadoParticipation(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("estado", participationService.obtenerEstadoDetalladoParticipacion(user.getUsername()));
        return "player/estado";
    }

    @GetMapping("/confirmar")
    public String confirmarForm(Model model) {
        model.addAttribute("formConfirmacion", new ParticipationConfirmationDTO());
        return "player/confirmar";
    }

    @PostMapping("/confirmar")
    public String confirmarPlayer(@AuthenticationPrincipal UserDetailsImpl user,
                                  @ModelAttribute ParticipationConfirmationDTO formConfirmacion) {
        participationService.confirmarParticipacion(user.getUsername(), formConfirmacion);
        return "redirect:/web/player/participacion/estado";
    }

    @PostMapping("/cancelar")
    public String cancelar(@AuthenticationPrincipal UserDetailsImpl user) {
        participationService.cancelarParticipacion(user.getUsername());
        return "redirect:/web/player/participacion/estado";
    }


}
