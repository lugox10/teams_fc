package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerStatsDTO;
import com.lugo.teams_fc.application.service.services.PlayerStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
@Tag(name = "Estadísticas de Jugadores", description = "Endpoints para consultar estadísticas individuales o generales de los jugadores")
public class PlayerStatsController {

    private final PlayerStatsService service;

    @GetMapping("/{username}")
    @Operation(
            summary = "Ver estadísticas por username",
            description = "Devuelve todas las estadísticas acumuladas de un jugador dado su username.",
            parameters = @Parameter(
                    name = "username",
                    description = "Username del jugador registrado en la plataforma",
                    required = true
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Estadísticas encontradas",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = PlayerStatsDTO.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Jugador no encontrado o sin estadísticas registradas",
                            content = @Content(
                                    mediaType = "application/json",
                                    examples = @ExampleObject(value = "{\"message\": \"Jugador no encontrado\"}")
                            )
                    )
            }
    )
    public PlayerStatsDTO getStatsByUsername(@PathVariable String username ) {
        return service.obtenerStatsPorUsername(username  );
    }

    @GetMapping
    @Operation(
            summary = "Listar estadísticas de todos los jugadores",
            description = "Devuelve un listado con las estadísticas de todos los jugadores registrados en el sistema.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Lista de estadísticas",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = PlayerStatsDTO.class)
                    )
            )
    )
    public List<PlayerStatsDTO> getAllStats() {
        return service.listarStatsDeTodosLosJugadores();
    }

    @GetMapping("/ranking/goleadores")
    @Operation(
            summary = "Ranking top 10 por goles",
            description = "Lista los 10 jugadores con más goles. En caso de empate, se ordena por asistencias y luego participaciones.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Ranking de goleadores",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = PlayerRankingDTO.class)
                    )
            )
    )
    public List<PlayerRankingDTO> getRankingPorGoles() {
        return service.obtenerRankingPorGoles();
    }

    @GetMapping("/ranking/asistencias")
    @Operation(
            summary = "Ranking top 10 por asistencias",
            description = "Lista los 10 jugadores con más asistencias. En caso de empate, se ordena por goles y luego participaciones.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Ranking de asistencias",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = PlayerRankingDTO.class)
                    )
            )
    )
    public List<PlayerRankingDTO> getRankingPorAsistencias() {
        return service.obtenerRankingPorAsistencias();
    }

}
