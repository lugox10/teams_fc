package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.JugadorParaRegistroDTO;
import com.lugo.teams_fc.application.dto.RegistroEstadisticasPorUsernameDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Encuentros - Admin", description = "Gestión de estadísticas de jugadores en un encuentro actual")
@RestController
@RequestMapping("/api/admin/encuentros")
@PreAuthorize("hasRole('ADMIN')")
public class registrarEstadisticasAdminController {

    private final MatchService matchService;
    private final PlayerRepository playerRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsRepository statsRepo;

    public registrarEstadisticasAdminController(
            MatchService matchService,
            PlayerRepository playerRepo,
            ParticipationPlayerRepository participationRepo,
            PlayerStatsRepository statsRepo
    ) {
        this.matchService = matchService;
        this.playerRepo = playerRepo;
        this.participationRepo = participationRepo;
        this.statsRepo = statsRepo;
    }

    @Operation(
            summary = "Registrar estadísticas del encuentro actual",
            description = "Actualiza goles y asistencias por jugador en el encuentro actual.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Estadísticas registradas correctamente"),
                    @ApiResponse(responseCode = "404", description = "Jugador o participación no encontrados", content = @Content)
            }
    )
    @PostMapping("/registrar-estadisticas")
    public ResponseEntity<String> registrarEstadisticas(
            @RequestBody @Valid List<RegistroEstadisticasPorUsernameDTO> registros) {

        Match match = matchService.verEncuentroSegunCrud ()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro activo"));

        String resumen = registros.stream().map(dto -> {
            Player jugador = playerRepo.findByUserNameIgnoreCase(dto.getUsername())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Jugador no encontrado: " + dto.getUsername()));

            ParticipationPlayer participacion = participationRepo
                    .findByJugadorIdAndEncuentroId(jugador.getId(), match.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Participación no encontrada para: " + dto.getUsername()));

            participacion.setGolesMarcados(dto.getGoles());
            participacion.setAsistencias(dto.getAsistencias());
            participationRepo.save(participacion);

            PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Estadísticas no encontradas para: " + dto.getUsername()));

            stats.setTotalGoles(stats.getTotalGoles() + dto.getGoles());
            stats.setTotalAsistencias(stats.getTotalAsistencias() + dto.getAsistencias());
            statsRepo.save(stats);


            return dto.getUsername().toUpperCase() + " → "
                    + dto.getGoles() + (dto.getGoles() == 1 ? " gol" : " goles") + ", "
                    + dto.getAsistencias() + (dto.getAsistencias() == 1 ? " asistencia" : " asistencias");

        }).collect(Collectors.joining(" | "));

        return ResponseEntity.ok(" Estadísticas registradas correctamente: " + resumen);
    }

    @Operation(
            summary = "Obtener jugadores confirmados para registrar estadísticas",
            description = "Devuelve los jugadores confirmados del encuentro con nombres y equipo asignado"
    )
    @GetMapping("/{id}/jugadores")
    public ResponseEntity<List<JugadorParaRegistroDTO>> obtenerJugadoresParaRegistro(
            @PathVariable Long id) {

        List<JugadorParaRegistroDTO> jugadores = matchService.obtenerJugadoresParaRegistro(id);
        return ResponseEntity.ok(jugadores);
    }

}
