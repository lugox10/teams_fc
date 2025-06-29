package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Tag(name = "Posiciones", description = "Obtiene la lista de posiciones disponibles")
@RestController
@RequestMapping("/api/posiciones")
public class PlayingPositionController {

    @Operation(summary = "Listar todas las posiciones", description = "Devuelve una lista de posiciones disponibles que un jugador puede ocupar")
    @GetMapping //funciona ok
    public List<String> listarPosiciones() {
        return Arrays.stream(PlayingPosition.values())
                .map(Enum::name)
                .toList();
    }
}

    // Este endpoint devuelve una lista de todas las posiciones disponibles
    // que un jugador puede ocupar en el equipo.
    // Ejemplo de respuesta: ["PORTERO", "DEFENSA", "CENTROCAMPISTA", "DELANTERO"]
