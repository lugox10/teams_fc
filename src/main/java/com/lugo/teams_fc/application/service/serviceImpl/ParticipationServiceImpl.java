package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ParticipationServiceImpl implements ParticipationService {

    private final PlayerRepository playerRepo;
    private final MatchService matchService;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsRepository statsRepo;

    public ParticipationServiceImpl(PlayerRepository playerRepo,
                                    MatchService matchService,
                                    ParticipationPlayerRepository participationRepo,
                                    PlayerStatsRepository statsRepo) {
        this.playerRepo = playerRepo;
        this.matchService = matchService;
        this.participationRepo = participationRepo;
        this.statsRepo = statsRepo;
    }

    @Override
    @Transactional
    public ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto) {
        Player jugador = playerRepo.findByUserNameIgnoreCase (userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo ()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro para hoy"));

        ParticipationPlayer participacion = participationRepo
                .findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró participación registrada"));

        PlayingPosition posicion = PlayingPosition.fromStringFlexible(dto.getPosicion());

        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        participacion.setFueArquero(posicion == PlayingPosition.ARQUERO);
        participationRepo.save(participacion);

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseGet(() -> {
                    PlayerStats nuevo = new PlayerStats();
                    nuevo.setJugador(jugador);
                    return nuevo;
                });

        stats.registrarParticipacion(posicion);
        List<ParticipationPlayer> historial = participationRepo.findByJugadorId(jugador.getId());
        stats.actualizarPosicionMasFrecuente(historial);
        statsRepo.save(stats);

        return ParticipationPlayerMapper.toDTO(participacion);
    }


    @Override
    @Transactional
    public ParticipationPlayerDTO adminConfirmarParticipacion(String userName) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO("arquero");
        return confirmarParticipacion(userName, dto);
    }

    @Override
    @Transactional
    public void cancelarParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase (userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo ()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro para hoy"));

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No estás registrado en el encuentro"));

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime inicio = encuentro.getFecha().atStartOfDay();
        long horas = ChronoUnit.HOURS.between(ahora, inicio);

        if (horas < 2) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes cancelar con menos de 2 horas de antelación");
        }

        participacion.setAsistenciaConfirmada(false);
        participationRepo.save(participacion);
    }

    @Override
    @Transactional
    public void adminCancelarParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase (userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo ()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro para hoy"));

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No está registrado en el encuentro"));

        participacion.setAsistenciaConfirmada(false);
        participationRepo.save(participacion);
    }
}
