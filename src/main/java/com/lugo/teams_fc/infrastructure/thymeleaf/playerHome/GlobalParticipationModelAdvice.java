package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

import java.util.Collections;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalParticipationModelAdvice {

    private final ParticipationService participationService;

    @ModelAttribute
    public void addParticipationAttributes(Model model) {
        // Verificar si hay un usuario autenticado
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = auth != null && auth.isAuthenticated() &&
                !(auth.getPrincipal() instanceof String && auth.getPrincipal().equals("anonymousUser"));

        if (!isAuthenticated) {
            // Usuario no autenticado: valores por defecto sin llamar al servicio
            model.addAttribute("participacion", new ParticipationConfirmationDTO());
            model.addAttribute("posicionesDisponibles", Collections.emptyList());
            model.addAttribute("totalCupos", 0);
            model.addAttribute("totalOcupados", 0);
            model.addAttribute("confirmBtnDisabled", true);
            return;
        }

        // Usuario autenticado: lógica original
        if (!participationService.hayEncuentroActivo()) {
            if (!model.containsAttribute("participacion")) {
                model.addAttribute("participacion", new ParticipationConfirmationDTO());
            }
            if (!model.containsAttribute("posicionesDisponibles")) {
                model.addAttribute("posicionesDisponibles", Collections.emptyList());
                model.addAttribute("totalCupos", 0);
                model.addAttribute("totalOcupados", 0);
                model.addAttribute("confirmBtnDisabled", true);
            }
        }
    }
}