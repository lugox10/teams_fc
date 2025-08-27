package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/web/admin/participacion")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminParticipationController {

    private final ParticipationService participationService;

    @PostMapping("/confirmar")
    public String confirmar(@RequestParam String userName,
                            @RequestParam String posicion,
                            RedirectAttributes redirectAttributes) {
        try {
            participationService.adminConfirmarParticipacion(userName, posicion);
            redirectAttributes.addFlashAttribute("success", "Jugador confirmado con éxito.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/web/stats/" + userName;

    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam String userName,
                           RedirectAttributes redirectAttributes) {
        try {
            participationService.adminCancelarParticipacion(userName);
            redirectAttributes.addFlashAttribute("success", "Participación cancelada con éxito.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/web/stats/" + userName;

    }
}

