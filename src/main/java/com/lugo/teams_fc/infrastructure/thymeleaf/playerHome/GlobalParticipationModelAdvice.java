package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalParticipationModelAdvice {

    private final ParticipationService participationService;

    @ModelAttribute
    public void addParticipationAttributes(Model model) {
        // Solo agregamos atributos si NO HAY encuentro activo
        // (para evitar que el formulario se rompa)

        if (!participationService.hayEncuentroActivo()) {
            // Si no hay encuentro, agregamos valores por defecto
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

        // Si HAY encuentro activo, NO hacemos nada
        // El controlador HomePlayerController se encargará de agregar los datos correctos
    }
}