package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome; // ajústalo si tu paquete es otro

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
        // No sobreescribimos si ya existe (por ejemplo cuando un controlador pone valores explícitos)
        if (!model.containsAttribute("participacion")) {
            model.addAttribute("participacion", new ParticipationConfirmationDTO());
        }

        // posicionesDisponibles: protegemos contra ausencia de encuentro o errores del servicio
        if (!model.containsAttribute("posicionesDisponibles")) {
            List<PositionDisponibilidadDTO> posiciones;
            try {
                // participationService.hayEncuentroActivo() evita lanzar cuando no hay encuentro
                if (participationService.hayEncuentroActivo()) {
                    posiciones = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
                    if (posiciones == null) posiciones = Collections.emptyList();
                } else {
                    posiciones = Collections.emptyList();
                }
            } catch (Exception ex) {
                // En caso de error, devolvemos lista vacía para no romper las vistas
                posiciones = Collections.emptyList();
            }
            model.addAttribute("posicionesDisponibles", posiciones);

            // Totales útiles para la vista
            int totalCupos = posiciones.stream().mapToInt(p -> Objects.requireNonNullElse(p.getTotal(), 0)).sum();
            int totalOcupados = posiciones.stream().mapToInt(p -> Objects.requireNonNullElse(p.getOcupados(), 0)).sum();
            model.addAttribute("totalCupos", totalCupos);
            model.addAttribute("totalOcupados", totalOcupados);

            // Bandera para deshabilitar botón confirmar si no hay cupos
            boolean confirmBtnDisabled = totalCupos <= 0 || totalOcupados >= totalCupos;
            model.addAttribute("confirmBtnDisabled", confirmBtnDisabled);
        }
    }
}
