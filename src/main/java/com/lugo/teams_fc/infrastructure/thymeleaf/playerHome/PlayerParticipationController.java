package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/web/player/participacion")
@RequiredArgsConstructor
public class PlayerParticipationController {

    private static final Logger log = LoggerFactory.getLogger(PlayerParticipationController.class);
    private final ParticipationService participationService;

    // ===============================
    // Estado de participación
    // ===============================
    @GetMapping("/estado")
    public String estadoParticipation(@AuthenticationPrincipal UserDetailsImpl user,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {

        String redirect = redirectIfNoMatch(redirectAttributes);
        if (redirect != null) return redirect;

        var estado = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
        model.addAttribute("estado", estado);
        return "player/estado-participacion";
    }

    // ===============================
    // Formulario confirmar
    // ===============================
    @GetMapping("/confirmar")
    public String confirmarForm(@AuthenticationPrincipal UserDetailsImpl user,
                                Model model,
                                RedirectAttributes redirectAttributes) {

        String redirect = redirectIfNoMatch(redirectAttributes);
        if (redirect != null) return redirect;

        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();

        boolean yaConfirmado =
                participationService.obtenerEstadoDetalladoParticipacion(user.getUsername())
                        .isConfirmado();

        model.addAttribute("participacion", new ParticipationConfirmationDTO());
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);
        model.addAttribute("yaConfirmado", yaConfirmado);

        return "player/confirmar-participacion";
    }

    // ===============================
    // Procesar confirmación (POST)
    // ===============================
    @PostMapping("/confirmar")
    public String procesarConfirmacion(@AuthenticationPrincipal UserDetailsImpl user,
                                       @RequestParam(value="posicion", required = false) String posicion,
                                       RedirectAttributes redirectAttributes) {

        log.info("POST /confirmar - usuario={} posicion={}", user.getUsername(), posicion);

        if (posicion == null || posicion.trim().isEmpty()) {
            addFlash(redirectAttributes,
                    "❌ Por favor, selecciona una posición válida",
                    "danger",
                    true);
            return "redirect:/web/player/home";
        }

        if (!participationService.hayEncuentroActivo()) {
            addFlash(redirectAttributes,
                    "⚠️ No hay un encuentro activo en este momento",
                    "warning",
                    false);
            return "redirect:/web/player/home";
        }

        try {
            ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO();
            dto.setPosicion(posicion);

            participationService.confirmarParticipacion(user.getUsername(), dto);

            addFlash(redirectAttributes,
                    "✅ ¡Confirmación exitosa, crack! A romperla en la cancha",
                    "success",
                    false);

        } catch (ResponseStatusException e) {
            String reason = e.getReason() != null ? e.getReason() : "Error al confirmar participación";
            addFlash(redirectAttributes,
                    "❌ " + reason,
                    "danger",
                    true);

        } catch (Exception e) {
            log.error("Error inesperado al confirmar participación", e);
            addFlash(redirectAttributes,
                    "❌ Error inesperado del sistema",
                    "danger",
                    true);
        }

        return "redirect:/web/player/home";
    }

    // ===============================
    // Cancelar participación (POST)
    // ===============================
    @PostMapping("/cancelar")
    public String cancelarParticipacion(@AuthenticationPrincipal UserDetailsImpl user,
                                        RedirectAttributes redirectAttributes) {

        if (!participationService.hayEncuentroActivo()) {
            addFlash(redirectAttributes,
                    "ℹ️ No hay encuentro activo actualmente",
                    "info",
                    false);
            return "redirect:/web/player/home";
        }

        try {
            participationService.cancelarParticipacion(user.getUsername());

            addFlash(redirectAttributes,
                    "✅ Tu participación ha sido cancelada",
                    "success",
                    false);

        } catch (ResponseStatusException e) {
            String reason = e.getReason() != null ? e.getReason() : "Error al cancelar participación";
            addFlash(redirectAttributes,
                    "❌ " + reason,
                    "danger",
                    false);
        } catch (Exception e) {
            log.error("Error inesperado al cancelar participación", e);
            addFlash(redirectAttributes,
                    "❌ Error inesperado del sistema",
                    "danger",
                    false);
        }

        return "redirect:/web/player/home";
    }

    // ===============================
    // Helper - Redirect si no hay match
    // ===============================
    private String redirectIfNoMatch(RedirectAttributes redirectAttributes) {
        if (!participationService.hayEncuentroActivo()) {
            addFlash(redirectAttributes,
                    "ℹ️ No hay encuentro activo actualmente",
                    "info",
                    false);
            return "redirect:/web/player/home";
        }
        return null;
    }

    // ===============================
    // Helper - centraliza flash attributes
    // ===============================
    private void addFlash(RedirectAttributes redirectAttributes,
                          String message,
                          String type,
                          boolean openConfirmModal) {
        redirectAttributes.addFlashAttribute("alertMessage", message);
        redirectAttributes.addFlashAttribute("alertType", type);
        redirectAttributes.addFlashAttribute("showToast", true);
        redirectAttributes.addFlashAttribute("openConfirmModal", openConfirmModal);
    }
}
