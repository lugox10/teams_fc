// ParticipationServiceImpl.java
package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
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
import java.util.*;
import java.util.stream.Collectors;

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
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro para hoy"));

        // Buscar o crear la participación
        ParticipationPlayer participacion = participationRepo
                .findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseGet(() -> {
                    ParticipationPlayer nueva = new ParticipationPlayer();
                    nueva.setJugador(jugador);
                    nueva.setEncuentro(encuentro);
                    nueva.setGolesMarcados(0);
                    nueva.setAsistencias(0);
                    nueva.setAsistenciaConfirmada(false);
                    nueva.setFueArquero(false);
                    return nueva;
                });

        if (participacion.isAsistenciaConfirmada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás confirmado en este encuentro, crack.");
        }

        PlayingPosition posicion = PlayingPosition.fromStringFlexible(dto.getPosicion());

        // Definimos los cupos máximos
        Map<PlayingPosition, Integer> maximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        int maxPermitido = maximos.getOrDefault(posicion, 0);

        long ocupados = participationRepo.findByEncuentroId(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() == posicion)
                .count();

        if (ocupados >= maxPermitido) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La posición " + posicion.name() + " ya no tiene cupos disponibles. Elegí otra, crack 🧠"
            );
        }

        // Solo arqueros reales pueden elegir esa posición
        if (posicion == PlayingPosition.ARQUERO && jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los arqueros reales pueden elegir esa posición, crack.");
        }

        // Asignar equipo automáticamente
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();

        long countA = participationRepo.findByEncuentroId(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getEquipo() != null && p.getEquipo().getId().equals(equipoA.getId()))
                .count();

        long countB = participationRepo.findByEncuentroId(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getEquipo() != null && p.getEquipo().getId().equals(equipoB.getId()))
                .count();

        Team equipoAsignado = (countA <= countB) ? equipoA : equipoB;

        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        participacion.setFueArquero(posicion == PlayingPosition.ARQUERO);
        participacion.setEquipo(equipoAsignado);

        participationRepo.save(participacion);

        // Actualizar o crear estadísticas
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
    public ParticipationStatusDTO obtenerEstadoDetalladoParticipacion (String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro programado"));

        Optional<ParticipationPlayer> op = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId());

        if (op.isPresent() && op.get().isAsistenciaConfirmada()) {
            ParticipationPlayer p = op.get();
            return new ParticipationStatusDTO(
                    true,
                    p.getEquipo() != null ? p.getEquipo().getNombre() : null,
                    p.getPosicionDeJuego(),
                    encuentro.getId()
            );
        }

        return new ParticipationStatusDTO (false, null, null, encuentro.getId());
    }




    @Override
    public List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual() {
        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro disponible"));

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroId(encuentro.getId());

        Map<PlayingPosition, Long> ocupadas = confirmados.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayer::getPosicionDeJuego,
                        Collectors.counting()
                ));

        Map<PlayingPosition, Integer> maximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        List<PositionDisponibilidadDTO> resultado = new ArrayList<>();

        for (Map.Entry<PlayingPosition, Integer> entry : maximos.entrySet()) {
            PlayingPosition pos = entry.getKey();
            int total = entry.getValue();
            int ocupados = ocupadas.getOrDefault(pos, 0L).intValue();
            int disponibles = Math.max(0, total - ocupados);

            resultado.add(new PositionDisponibilidadDTO(
                    pos.name(),   // nombre posición
                    total,        // total cupos
                    ocupados,     // ocupados
                    disponibles   // disponibles
            ));
        }

        return resultado;
    }


    @Override
    public ParticipationPlayerDTO adminConfirmarParticipacion (String userName, String posicion) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO(posicion);
        return confirmarParticipacion(userName, dto);
    }


    @Override
    public void cancelarParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo()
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
    public void adminCancelarParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro para hoy"));

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No está registrado en el encuentro"));

        participacion.setAsistenciaConfirmada(false);
        participationRepo.save(participacion);
    }
}
