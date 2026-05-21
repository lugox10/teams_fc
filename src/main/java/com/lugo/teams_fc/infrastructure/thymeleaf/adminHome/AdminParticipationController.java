package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.services.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(AdminParticipationController.class);

    private final ParticipationService participationService;

    @PostMapping("/confirmar")
    public String confirmar(@RequestParam("userName") String userName,
                            @RequestParam("posicion") String posicion,
                            @RequestParam("leagueId") Long leagueId,
                            RedirectAttributes redirectAttributes) {

        if (!participationService.hayEncuentroActivo(leagueId)) {
            redirectAttributes.addFlashAttribute("alertMessage", "No hay encuentro activo en esta liga.");
            redirectAttributes.addFlashAttribute("alertType", "warning");
            return "redirect:/web/stats/" + userName;
        }

        try {
            participationService.adminConfirmarParticipacion(userName, posicion, leagueId);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Jugador confirmado con éxito en la posición " + posicion);
            redirectAttributes.addFlashAttribute("alertType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("alertMessage",
                    e.getMessage() != null ? "❌ " + e.getMessage() : "❌ Error al confirmar participación.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
        }
        redirectAttributes.addFlashAttribute("showToast", true);
        return "redirect:/web/stats/" + userName;
    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam("userName") String userName,
                           @RequestParam("leagueId") Long leagueId,
                           RedirectAttributes redirectAttributes) {

        if (!participationService.hayEncuentroActivo(leagueId)) {
            redirectAttributes.addFlashAttribute("alertMessage", "No hay encuentro activo en esta liga.");
            redirectAttributes.addFlashAttribute("alertType", "warning");
            return "redirect:/web/stats/" + userName;
        }

        try {
            participationService.adminCancelarParticipacion(userName, leagueId);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Participación cancelada con éxito.");
            redirectAttributes.addFlashAttribute("alertType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("alertMessage",
                    e.getMessage() != null ? "❌ " + e.getMessage() : "❌ Error al cancelar participación.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
        }
        redirectAttributes.addFlashAttribute("showToast", true);
        return "redirect:/web/stats/" + userName;
    }
}