package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.Player;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Confirmación de asistencia (Usuario)", description = "Confirmación de asistencia del jugador autenticado al encuentro actual")
@RestController
@RequestMapping("/api/user/participacion")
@PreAuthorize("hasRole('USER')")
public class ParticipationUserController {

    private final ParticipationService participationService;
    private final PlayerService playerService;

    public ParticipationUserController(ParticipationService participationService, PlayerService playerService) {
        this.participationService = participationService;
        this.playerService = playerService;
    }

    @Operation(
            summary = "Confirmar participación en el partido actual",
            description = "El jugador indica su asistencia y la posición en la que desea jugar. " +
                    "Si la posición ya está ocupada, el sistema lo notificará y deberá escoger otra."
    )
    @PostMapping("/confirmar")//ok funcional este hpta
    public ResponseEntity<ParticipationPlayerDTO> confirmarParticipacion(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ParticipationConfirmationDTO dto
    ) {
        String userName = userDetails.getUsername();
        ParticipationPlayerDTO result = participationService.confirmarParticipacion(userName, dto);
        return ResponseEntity.ok(result);

    }

    @GetMapping("/obtenerEstadoDetalladoParticipacionPlayer")//ok
    public ResponseEntity<ParticipationStatusDTO> obtenerEstadoDetalladoParticipacion(@AuthenticationPrincipal UserDetails userDetails) {
        String userName = userDetails.getUsername();
        ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(userName);
        return ResponseEntity.ok(estado);
    }


}
