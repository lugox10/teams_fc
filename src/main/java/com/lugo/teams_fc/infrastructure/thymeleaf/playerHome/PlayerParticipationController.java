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

    /**
     * Muestra el estado actual de la participación
     */
    @GetMapping("/estado")
    public String estadoParticipation(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
        model.addAttribute("estado", estado);
        return "player/estado-participacion"; // Renombrar vista para que sea más explícita
    }

    /**
     * Muestra formulario de confirmación con posiciones disponibles
     */
    @GetMapping("/confirmar")
    public String confirmarForm(Model model) {
        List<PositionDisponibilidadDTO> posicionesDisponibles =
                participationService.obtenerPosicionesDisponiblesDelEncuentroActual();

        model.addAttribute("participacion", new ParticipationConfirmationDTO());
        model.addAttribute("posicionesDisponibles", posicionesDisponibles);

        return "player/confirmar-participacion";
    }




    @PostMapping("/confirmar")
    public String procesarConfirmacion(
            @Valid @ModelAttribute("participacion") ParticipationConfirmationDTO participacionDto,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetailsImpl user,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            // Si hay error, recargamos posiciones y volvemos a la vista para mostrar errores
            model.addAttribute("posicionesDisponibles", participationService.obtenerPosicionesDisponiblesDelEncuentroActual());
            model.addAttribute("usuario", user.getUsername());
            return "player/confirmar-participacion";
        }

        try {
            participationService.confirmarParticipacion(user.getUsername(), participacionDto);
            redirectAttributes.addFlashAttribute("success", "¡Confirmación exitosa, crack! A romperla en la cancha.");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/web/player/participacion/confirmar";
        }

        return "redirect:/web/player/home"; // o donde quieras llevar al usuario tras confirmar
    }


    @PostMapping("/cancelar")
    public String cancelarParticipacion(@AuthenticationPrincipal UserDetailsImpl user,
                                        RedirectAttributes redirectAttributes) {
        try {
            participationService.cancelarParticipacion(user.getUsername());
            redirectAttributes.addFlashAttribute("success", "Tu participación ha sido cancelada.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/web/player/home";
    }




}
