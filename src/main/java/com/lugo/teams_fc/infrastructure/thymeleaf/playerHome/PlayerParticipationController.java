package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/web/player/participacion")
@RequiredArgsConstructor
public class PlayerParticipationController {

    private final ParticipationService participationService;


    @GetMapping("/estado")
    public String estadoParticipation(@AuthenticationPrincipal UserDetailsImpl user, Model model,
                                      RedirectAttributes redirectAttributes) {
        if (redirectIfNoMatch(redirectAttributes) != null) return redirectIfNoMatch(redirectAttributes);

        var estado = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
        model.addAttribute("estado", estado);
        return "player/estado-participacion";
    }

    @GetMapping("/confirmar")
    public String confirmarForm(Model model,
                                RedirectAttributes redirectAttributes,
                                @AuthenticationPrincipal UserDetailsImpl user) {

        if (redirectIfNoMatch(redirectAttributes) != null)
            return redirectIfNoMatch(redirectAttributes);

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


    @PostMapping("/confirmar")
    public String procesarConfirmacion(
            @AuthenticationPrincipal UserDetailsImpl user,
            @Valid @ModelAttribute("participacion") ParticipationConfirmationDTO participacionDto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("posicionesDisponibles", participationService.obtenerPosicionesDisponiblesDelEncuentroActual());
            return "public/playerParticipation/confirmarParticipacionForm";
        }

        if (!participationService.hayEncuentroActivo()) {
            redirectAttributes.addFlashAttribute("error", "No hay un encuentro activo en este momento.");
            return "redirect:/web/player/home-player";
        }

        try {
            participationService.confirmarParticipacion(user.getUsername(), participacionDto);
            redirectAttributes.addFlashAttribute("success", "¡Confirmación exitosa, crack! A romperla en la cancha.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("error", e.getReason());
            return "redirect:/web/player/participacion/confirmar";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error inesperado: " + e.getMessage());
            return "redirect:/web/player/participacion/confirmar";
        }

        return "redirect:/web/player/perfil";
    }


    @PostMapping("/cancelar")
    public String cancelarParticipacion(@AuthenticationPrincipal UserDetailsImpl user,
                                        RedirectAttributes redirectAttributes) {

        if (!participationService.hayEncuentroActivo ()) {
            redirectAttributes.addFlashAttribute("info", "No hay encuentro activo actualmente.");
            return "redirect:/web/player/home-player";
        }

        try {
            participationService.cancelarParticipacion(user.getUsername());
            redirectAttributes.addFlashAttribute("success", "Tu participación ha sido cancelada.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/web/player/home-player";
    }

    private String redirectIfNoMatch(RedirectAttributes redirectAttributes) {
        if (!participationService.hayEncuentroActivo()) {
            redirectAttributes.addFlashAttribute("info", "No hay encuentro activo actualmente.");
            return "redirect:/web/player/home";
        }
        return null;
    }


}

