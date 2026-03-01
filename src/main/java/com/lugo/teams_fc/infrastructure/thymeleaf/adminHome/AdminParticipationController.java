package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.ParticipationService;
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
                            RedirectAttributes redirectAttributes) {

        // ✅ SOLO AGREGAR ESTAS 3 LÍNEAS AL INICIO
        if (!participationService.hayEncuentroActivo()) {
            return "redirect:/web/adminHome/admin/crear-encuentro?sinEncuentro";
        }

        try {
            participationService.adminConfirmarParticipacion(userName, posicion);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Jugador confirmado con éxito en la posición " + posicion);
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            log.info("Admin: confirmado {} en posición {}", userName, posicion);
        } catch (Exception e) {
            log.error("Error confirmando participación de {}: {}", userName, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("alertMessage",
                    e.getMessage() != null ? "❌ " + e.getMessage() : "❌ Error al confirmar participación.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/stats/" + userName;
    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam("userName") String userName,
                           RedirectAttributes redirectAttributes) {
        try {
            participationService.adminCancelarParticipacion(userName);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Participación cancelada con éxito.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            log.info("Admin: cancelada participación de {}", userName);
        } catch (Exception e) {
            log.error("Error cancelando participación de {}: {}", userName, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("alertMessage",
                    e.getMessage() != null ? "❌ " + e.getMessage() : "❌ Error al cancelar participación.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/stats/" + userName;
    }
}