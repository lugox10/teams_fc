package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Participaciones", description = "Consulta de jugadores que participaron en un encuentro")
@RestController
@RequestMapping("/admin/participaciones")
@PreAuthorize("hasRole('ADMIN')")
public class ParticipationAdminController {

    private final ParticipationPlayerRepository participationRepo;
    private final MatchRepository matchRepo;
    private final ParticipationService participationService;

    public ParticipationAdminController(
            ParticipationPlayerRepository participationRepo,
            MatchRepository matchRepo,
            ParticipationService participationService
    ) {
        this.participationRepo = participationRepo;
        this.matchRepo = matchRepo;
        this.participationService = participationService;
    }

    @Operation(
            summary = "Listar participaciones por encuentro",
            description = "Devuelve todas las participaciones de jugadores en un encuentro específico. "
                    + "Cada participación incluye la posición jugada. "
                    + "Para conocer las posiciones válidas, consulta `/api/posiciones`."
    )
    @GetMapping("/encuentro/{id}")//para organizar en impl
    public ResponseEntity<List<ParticipationPlayerDTO>> listarParticipaciones(@PathVariable Long id) {
        Match encuentro = matchRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Encuentro no encontrado"));

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId(id);

        List<ParticipationPlayerDTO> dtos = participaciones.stream().map(part -> {
            var jugador = part.getJugador();
            var dto = new ParticipationPlayerDTO();
            dto.setId(part.getId());
            dto.setAsistenciaConfirmada(part.isAsistenciaConfirmada());
            dto.setFueArquero(part.isFueArquero());
            dto.setPosicionDeJuego(part.getPosicionDeJuego());
            dto.setGolesMarcados(part.getGolesMarcados());
            dto.setAsistencias(part.getAsistencias());
            dto.setJugadorId(jugador.getId());
            dto.setUserName(jugador.getUserName());
            dto.setNombreJugador(jugador.getName() + " " + jugador.getLastName());
            dto.setEncuentroId(encuentro.getId());
            dto.setJornada(encuentro.getJornada());
            dto.setFecha(encuentro.getFecha()
                    .format(DateTimeFormatter.ISO_LOCAL_DATE));
            return dto;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }


    @Operation(
            summary = "Confirmar participación de un jugador en nombre del admin",
            description = "Permite al administrador confirmar la participación de un jugador indicando el nombre de usuario y la posición."
    )
    @PostMapping("/confirmar")//falta probar
    public ResponseEntity<ParticipationPlayerDTO> adminConfirmarParticipacion (
            @RequestParam String userName,
            @RequestParam String posicion
    ) {
        ParticipationPlayerDTO result = participationService.adminConfirmarParticipacion(userName, posicion);
        return ResponseEntity.ok(result);
    }


}
