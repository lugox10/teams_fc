package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/web/admin/participacion")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class AdminParticipationController {

    private final ParticipationService participationService;

    /**
     * Confirmar participación por admin.
     * Si el header "Referer" existe y contiene "/web/stats/" redirige a esa URL (recarga la misma página).
     * Si no, redirige por defecto a /web/stats/{userName}.
     */
    @PostMapping("/admin/confirmar")
    public String confirmarParticipacionAdmin(
            @RequestParam("userName") String userName,
            @Valid @ModelAttribute("participacion") ParticipationConfirmationDTO participacionDto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("posicionesDisponibles", participationService.obtenerPosicionesDisponiblesDelEncuentroActual());
            return "player/player-stats"; // 🔥 recargar misma vista stats
        }

        if (!participationService.hayEncuentroActivo()) {
            redirectAttributes.addFlashAttribute("error", "No hay un encuentro activo en este momento.");
            return "redirect:/web/stats/" + userName;
        }

        try {
            participationService.confirmarParticipacion(userName, participacionDto);
            redirectAttributes.addFlashAttribute("success", "El jugador " + userName + " fue confirmado ✅.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("error", e.getReason());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error inesperado: " + e.getMessage());
        }

        return "redirect:/web/stats/" + userName; // 🔥 se queda en stats, no salta a perfil
    }


    /**
     * Cancelar participación por admin (similar lógica de redirect).
     */
    @PostMapping("/admin/cancelar")
    public String cancelarParticipacionAdmin(
            @RequestParam("userName") String userName,
            RedirectAttributes redirectAttributes) {

        if (!participationService.hayEncuentroActivo()) {
            redirectAttributes.addFlashAttribute("error", "No hay un encuentro activo en este momento.");
            return "redirect:/web/stats/" + userName;
        }

        try {
            participationService.cancelarParticipacion(userName);
            redirectAttributes.addFlashAttribute("success", "El jugador " + userName + " fue cancelado ❌.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("error", e.getReason());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error inesperado: " + e.getMessage());
        }

        return "redirect:/web/stats/" + userName; // 🔥 se queda en stats
    }

}
