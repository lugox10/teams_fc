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
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = obtenerOcrearParticipacion(jugador, encuentro);

        if (participacion.isAsistenciaConfirmada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás confirmado en este encuentro, crack.");
        }

        PlayingPosition posicion = validarYObtenerPosicion(dto.getPosicion());

        validarCuposDisponibles(encuentro, jugador, posicion);

        Team equipoAsignado = asignarEquipo(encuentro, jugador, posicion);

        // Actualizar participación
        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        participacion.setFueArquero(posicion == PlayingPosition.ARQUERO);
        participacion.setEquipo(equipoAsignado);

        participationRepo.save(participacion);

        actualizarEstadisticas(jugador, posicion);

        return ParticipationPlayerMapper.toDTO(participacion);
    }

    @Override
    public ParticipationStatusDTO obtenerEstadoDetalladoParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase (userName).orElseThrow (() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = validarEncuentroActivo ();

        Optional<ParticipationPlayer> op = participationRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalse (jugador.getId (), encuentro.getId ());


        if (op.isPresent () && op.get ().isAsistenciaConfirmada ()) {
            ParticipationPlayer p = op.get ();
            return new ParticipationStatusDTO (true, p.getEquipo () != null ? p.getEquipo ().getNombre () : "Sin equipo", p.getPosicionDeJuego (), encuentro.getId (), jugador.getId (), jugador);
        }
        else {
            ParticipationStatusDTO status = new ParticipationStatusDTO ();
            status.setConfirmado (false);
            status.setEncuentroId (encuentro.getId ());
            status.setJugadorId (jugador.getId ());
            status.setUsername (jugador);
            return status;
        }
    }


    @Override
    public List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual() {
        Match encuentro = validarEncuentroActivo();

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId());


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
                    pos.name(),
                    total,
                    ocupados,
                    disponibles
            ));
        }

        return resultado;
    }

    @Override
    public ParticipationPlayerDTO adminConfirmarParticipacion(String userName, String posicion) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO();
        dto.setPosicion(posicion);
        return confirmarParticipacion(userName, dto);
    }

    @Transactional
    public void cancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime fechaHoraEncuentro = LocalDateTime.of(encuentro.getFecha(), encuentro.getHoraInicio());

        if (ahora.isAfter(fechaHoraEncuentro.minusHours(2))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes cancelar tu asistencia faltando menos de 2 horas");
        }

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No estás registrado o ya cancelaste"));

        participacion.setCancelada(true);
        participationRepo.save(participacion);

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estadísticas del jugador no encontradas"));

        stats.registrarCancelacionParticipacion(participacion.getPosicionDeJuego());

        // Actualizar posición más frecuente solo con participaciones activas
        List<ParticipationPlayer> participacionesActivas = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        stats.actualizarPosicionMasFrecuente(participacionesActivas);

        statsRepo.save(stats);
    }


    @Transactional
    public void adminCancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No está registrado en el encuentro"));

        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La participación ya está cancelada");
        }

        participacion.setCancelada(true);
        participationRepo.save(participacion);

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estadísticas del jugador no encontradas"));

        stats.registrarCancelacionParticipacion(participacion.getPosicionDeJuego());

        List<ParticipationPlayer> participacionesActivas = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        stats.actualizarPosicionMasFrecuente(participacionesActivas);

        statsRepo.save(stats);
    }


    // ----- Métodos privados -----

    private Player validarJugadorExistente(String userName) {
        return playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));
    }

    private Match validarEncuentroActivo() {
        return matchService.verEncuentroSegunCrud()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro programado"));
    }

    private ParticipationPlayer obtenerOcrearParticipacion(Player jugador, Match encuentro) {
        Optional<ParticipationPlayer> opt = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId());
        if (opt.isPresent()) {
            ParticipationPlayer p = opt.get();
            // Si estaba cancelada, la resucitamos para confirmar participación
            if (p.isCancelada()) {
                p.setCancelada(false);
                p.setAsistenciaConfirmada(false); // para evitar conflicto, luego se setea true en confirmarParticipacion
            }
            return p;
        } else {
            ParticipationPlayer nueva = new ParticipationPlayer();
            nueva.setJugador(jugador);
            nueva.setEncuentro(encuentro);
            nueva.setGolesMarcados(0);
            nueva.setAsistencias(0);
            nueva.setAsistenciaConfirmada(false);
            nueva.setFueArquero(false);
            return nueva;
        }
    }


    private PlayingPosition validarYObtenerPosicion(String posicionStr) {
        try {
            return PlayingPosition.valueOf(posicionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Posición inválida: " + posicionStr);
        }
    }

    private void validarCuposDisponibles(Match encuentro, Player jugador, PlayingPosition posicion) {
        Map<PlayingPosition, Integer> maximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        boolean todosOcupados = maximos.entrySet().stream().allMatch(entry -> {
            long ocupados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                    .filter(ParticipationPlayer::isAsistenciaConfirmada)
                    .filter(p -> p.getPosicionDeJuego() == entry.getKey())
                    .count();
            return ocupados >= entry.getValue();
        });

        if (todosOcupados) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Todos los cupos del encuentro están llenos, no se puede confirmar participación.");
        }

        int maxPermitido = maximos.getOrDefault(posicion, 0);

        long ocupados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() == posicion)
                .count();

        if (ocupados >= maxPermitido) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La posición " + posicion.name() + " ya no tiene cupos disponibles.");
        }

        if (posicion == PlayingPosition.ARQUERO && jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo los arqueros reales pueden elegir esa posición.");
        }
    }

    private Team asignarEquipo(Match encuentro, Player jugador, PlayingPosition posicion) {
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();
        long totalConfirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();


        CuposEquipo cupos = new CuposEquipo(equipoA, equipoB);

        Team destino = null;

        switch (posicion) {
            case DEFENSA:
            case VOLANTE:
                destino = cupos.libresDefensivosA() > 0 ? equipoA
                        : cupos.libresDefensivosB() > 0 ? equipoB
                        : null;
                break;
            case MEDIOCAMPISTA:
                destino = cupos.libresMediosA() > 0 ? equipoA
                        : cupos.libresMediosB() > 0 ? equipoB
                        : null;
                break;
            case DELANTERO:
            case THE_BEST_PLAYER:
                destino = cupos.libresOfensivosA() > 0 ? equipoA
                        : cupos.libresOfensivosB() > 0 ? equipoB
                        : null;
                break;
            case ARQUERO:
                if (jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo arqueros reales pueden elegir esa posición");
                }
                if (totalConfirmados >= 16) {
                    destino = cupos.libresArqA() > 0 ? equipoA
                            : cupos.libresArqB() > 0 ? equipoB
                            : null;
                } else {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Esperá a que se llenen otros puestos antes de confirmar como arquero");
                }
                break;
        }

        if (destino == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No hay cupo disponible para tu posición: " + posicion.name());
        }

        return destino;
    }

    private void actualizarEstadisticas(Player jugador, PlayingPosition posicion) {
        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseGet(() -> {
                    PlayerStats nuevo = new PlayerStats();
                    nuevo.setJugador(jugador);
                    return nuevo;
                });

        if (posicion != null) {
            stats.registrarParticipacion(posicion);
        }

        List<ParticipationPlayer> historial = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        historial = historial.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());


        stats.actualizarPosicionMasFrecuente(historial);
        statsRepo.save(stats);
    }

    private static class CuposEquipo {
        private final Map<PlayingPosition, Long> countA, countB;

        CuposEquipo(Team a, Team b) {
            this.countA = contar(a.getParticipaciones());
            this.countB = contar(b.getParticipaciones());
        }

        private static Map<PlayingPosition, Long> contar(List<ParticipationPlayer> list) {
            return list.stream()
                    .filter(ParticipationPlayer::isAsistenciaConfirmada)
                    .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));
        }

        int libresDefensivosA() {
            int def = countA.getOrDefault(PlayingPosition.DEFENSA, 0L).intValue();
            int vol = countA.getOrDefault(PlayingPosition.VOLANTE, 0L).intValue();
            return 4 - (def + vol);
        }

        int libresOfensivosA() {
            int del = countA.getOrDefault(PlayingPosition.DELANTERO, 0L).intValue();
            int best = countA.getOrDefault(PlayingPosition.THE_BEST_PLAYER, 0L).intValue();
            return 4 - (del + best);
        }

        int libresMediosA() {
            return 2 - countA.getOrDefault(PlayingPosition.MEDIOCAMPISTA, 0L).intValue();
        }

        int libresArqA() {
            return 1 - countA.getOrDefault(PlayingPosition.ARQUERO, 0L).intValue();
        }

        int libresDefensivosB() {
            int def = countB.getOrDefault(PlayingPosition.DEFENSA, 0L).intValue();
            int vol = countB.getOrDefault(PlayingPosition.VOLANTE, 0L).intValue();
            return 4 - (def + vol);
        }

        int libresOfensivosB() {
            int del = countB.getOrDefault(PlayingPosition.DELANTERO, 0L).intValue();
            int best = countB.getOrDefault(PlayingPosition.THE_BEST_PLAYER, 0L).intValue();
            return 4 - (del + best);
        }

        int libresMediosB() {
            return 2 - countB.getOrDefault(PlayingPosition.MEDIOCAMPISTA, 0L).intValue();
        }

        int libresArqB() {
            return 1 - countB.getOrDefault(PlayingPosition.ARQUERO, 0L).intValue();
        }
    }
}
