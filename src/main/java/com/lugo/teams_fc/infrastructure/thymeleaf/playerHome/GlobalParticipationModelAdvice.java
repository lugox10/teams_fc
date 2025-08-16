package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome; // ajústalo si tu paquete es otro

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

import java.util.List;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalParticipationModelAdvice {

    private final ParticipationService participationService;

    @ModelAttribute
    public void addParticipationAttributes(Model model) {
        // Solo agregamos si no están (evita sobreescribir atributos específicos de controladores)
        if (!model.containsAttribute("participacion")) {
            model.addAttribute("participacion", new ParticipationConfirmationDTO());
        }
        if (!model.containsAttribute("posicionesDisponibles")) {
            List<PositionDisponibilidadDTO> posiciones =
                    participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            model.addAttribute("posicionesDisponibles", posiciones);
        }
    }
}
