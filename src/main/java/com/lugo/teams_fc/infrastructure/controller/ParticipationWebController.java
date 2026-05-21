package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(path = "/api/player/participacion")
public class ParticipationWebController {

    private final ParticipationService participationService;

    public ParticipationWebController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    /**
     * Form clásico (Thymeleaf). consume x-www-form-urlencoded (por defecto).
     * Explicitamos consumes para que Spring no lo confunda con el endpoint JSON.
     */
    @PostMapping(path = "/confirmar", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public String confirmarForm(
            @AuthenticationPrincipal UserDetails userDetails,
            @ModelAttribute ParticipationConfirmationDTO dto,
            RedirectAttributes redirect
    ) {
        try {
            participationService.confirmarParticipacion(userDetails.getUsername(), dto);
            redirect.addFlashAttribute("flash_success", "Confirmación exitosa. ¡Te esperamos en la cancha!");
            return "redirect:/web/player/home";
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            redirect.addFlashAttribute("flash_error", ex.getReason());
            return "redirect:/web/player/home";
        } catch (Exception ex) {
            redirect.addFlashAttribute("flash_error", "Error procesando la confirmación");
            return "redirect:/web/player/home";
        }
    }
}
