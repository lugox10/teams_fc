package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.EncuentroCierreDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.JugadorParaRegistroDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.RegistroEstadisticasPorUsernameDTO;
import com.lugo.teams_fc.application.service.services.MatchService;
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

        Match match = matchService.verEncuentroSegunCrud()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro activo"));

        String resumen = registros.stream().map(dto -> {
            Player jugador = playerRepo.findByUserNameIgnoreCase(dto.getUserName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Jugador no encontrado: " + dto.getUserName()));

            ParticipationPlayer participacion = participationRepo
                    .findByJugadorIdAndEncuentroId(jugador.getId(), match.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Participación no encontrada para: " + dto.getUserName()));

            participacion.setGolesMarcados(dto.getGoles());
            participacion.setAsistencias(dto.getAsistencias());
            participationRepo.save(participacion);

            PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Estadísticas no encontradas para: " + dto.getUserName()));

            stats.setTotalGoles(stats.getTotalGoles() + dto.getGoles());
            stats.setTotalAsistencias(stats.getTotalAsistencias() + dto.getAsistencias());
            statsRepo.save(stats);

            return dto.getUserName().toUpperCase() + " → "
                    + dto.getGoles() + (dto.getGoles() == 1 ? " gol" : " goles") + ", "
                    + dto.getAsistencias() + (dto.getAsistencias() == 1 ? " asistencia" : " asistencias");

        }).collect(Collectors.joining(" | "));

        return ResponseEntity.ok("Estadísticas registradas correctamente: " + resumen);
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

    @Operation(
            summary = "Cerrar encuentro y registrar estadísticas",
            description = "Registra estadísticas de los jugadores y marca el encuentro como cerrado.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Encuentro cerrado y estadísticas registradas"),
                    @ApiResponse(responseCode = "404", description = "Encuentro no encontrado", content = @Content),
                    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content)
            }
    )
    @PostMapping("/cerrar-y-registrar")
    public ResponseEntity<String> cerrarYRegistrarEstadisticas(
            @RequestBody @Valid EncuentroCierreDTO cierreDTO) {

        matchService.guardarEstadisticasDelEncuentro(cierreDTO.getEncuentroId(), cierreDTO);
        return ResponseEntity.ok("Encuentro cerrado y estadísticas registradas correctamente 🧾✅");
    }

}
