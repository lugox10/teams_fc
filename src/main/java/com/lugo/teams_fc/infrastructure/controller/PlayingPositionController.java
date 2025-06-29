package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Tag(name = "Posiciones", description = "Operaciones relacionadas con posiciones disponibles para partidos")
@RestController
@RequestMapping("/api/posiciones")
public class PlayingPositionController {

    private final ParticipationService participationService;

    public PlayingPositionController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    @Operation(
            summary = "Listar todas las posiciones posibles",
            description = "Devuelve una lista con todos los valores válidos del enum PlayingPosition",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Lista de posiciones disponibles",
                            content = @Content(array = @ArraySchema(schema = @Schema(example = "DEFENSA")))
                    )
            }
    )
    @GetMapping // esto solo muestra posiciones y ya debe mostrar todas las posiciones del partido y quien las ocupa
    public List<String> listarTodasLasPosiciones() {
        return Arrays.stream(PlayingPosition.values())
                .map(Enum::name)
                .toList();
    }

    @Operation(
            summary = "Listar posiciones disponibles para el encuentro actual",
            description = "Devuelve las posiciones aún no ocupadas y cuántos cupos quedan disponibles para el partido de hoy",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Lista de posiciones con sus cupos restantes",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = PositionDisponibilidadDTO.class)))
                    ),
                    @ApiResponse(responseCode = "403", description = "El usuario no está autenticado o no tiene el rol USER")
            }
    )
    @GetMapping("/disponibles")
    public List<PositionDisponibilidadDTO> listarPosicionesDisponibles() {
        return participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
    }
}
