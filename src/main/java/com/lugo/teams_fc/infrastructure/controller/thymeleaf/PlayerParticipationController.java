package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping ("/web/player")
public class PlayerParticipationController {

    private final ParticipationService participationService;

    public PlayerParticipationController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    @GetMapping("/form/confirmar")
    public String mostrarFormularioConfirmacion(Model model) {
        model.addAttribute("posiciones", participationService.obtenerPosicionesDisponiblesDelEncuentroActual());
        return "user/confirmar-participacion";
    }

    @PostMapping("/confirmar")
    public String confirmarParticipacion(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam("posicion") String posicion,
            RedirectAttributes redirectAttributes) {

        try {
            ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO(posicion);
            participationService.confirmarParticipacion(user.getUsername(), dto);
            redirectAttributes.addFlashAttribute("success", "¡Participación confirmada con éxito!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }

        return "redirect:/web/player/form/confirmar";
    }

    @GetMapping("/estado")
    public String verEstadoParticipacion(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
        model.addAttribute("estado", estado);
        return "user/estado-participacion";
    }
}