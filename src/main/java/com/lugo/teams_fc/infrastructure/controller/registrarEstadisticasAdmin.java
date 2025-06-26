package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.RegistroEstadisticasPorUsernameDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/encuentros")
@PreAuthorize("hasRole('ADMIN')")
public class registrarEstadisticasAdmin {

    private final MatchService matchService;
    private final PlayerRepository playerRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsRepository statsRepo;

    public registrarEstadisticasAdmin (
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

    @PostMapping("/registrar-estadisticas")
    public ResponseEntity<String> registrarEstadisticas (
            @RequestBody @Valid List<RegistroEstadisticasPorUsernameDTO> registros) {

        // 1) Obtengo el encuentro de hoy
        Match match = matchService.obtenerEncuentroDeHoy()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro activo"));

        // 2) Itero sobre cada dto
        for (RegistroEstadisticasPorUsernameDTO dto : registros) {
            // 2.1) Busco al jugador por username
            Player jugador = playerRepo.findByUserName(dto.getUsername())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Jugador no encontrado: " + dto.getUsername()));

            // 2.2) Recupero la participación del jugador en el encuentro
            ParticipationPlayer participacion = participationRepo
                    .findByJugadorIdAndEncuentroId(jugador.getId(), match.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Participación no encontrada para: " + dto.getUsername()));

            // 2.3) Actualizo goles y asistencias en la participación
            participacion.setGolesMarcados(dto.getGoles());
            participacion.setAsistencias(dto.getAsistencias());
            participationRepo.save(participacion);

            // 2.4) Actualizo estadísticas acumuladas
            PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Estadísticas no encontradas para: " + dto.getUsername()));

            stats.setTotalGoles(stats.getTotalGoles() + dto.getGoles());
            stats.setTotalAsistencias(stats.getTotalAsistencias() + dto.getAsistencias());
            statsRepo.save(stats);
        }

        return ResponseEntity.ok("✅ Estadísticas registradas correctamente");
    }
}
