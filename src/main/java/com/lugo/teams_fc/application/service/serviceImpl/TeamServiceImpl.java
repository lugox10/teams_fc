// TeamServiceImpl.java (versión corregida con uso de getEquipoA/B en lugar de getEquipos())
package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.*;
import java.util.stream.Collectors;

@Service

public class TeamServiceImpl implements TeamService {

    private final PlayerRepository playerRepo;
    private final MatchService matchService;
    private final TeamRepository teamRepo;
    private final ParticipationPlayerRepository participationRepo;

    public TeamServiceImpl(PlayerRepository playerRepo,
                           MatchService matchService,
                           TeamRepository teamRepo,
                           ParticipationPlayerRepository participationRepo) {
        this.playerRepo = playerRepo;
        this.matchService = matchService;
        this.teamRepo = teamRepo;
        this.participationRepo = participationRepo;
    }

    @Override
    @Transactional
    public Team asignarJugadorAlEncuentroDeHoy(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = matchService.verEncuentroSegunCrud ()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        if (participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Jugador ya registrado en este encuentro");
        }

        long totalConfirmados = participationRepo.findByEncuentroId(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();
        if (totalConfirmados >= 18) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Se alcanzó el límite de 18 jugadores");
        }

        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();

        if (equipoA.getParticipaciones().size() >= 9 && equipoB.getParticipaciones().size() >= 9) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ambos equipos completos");
        }

        CuposEquipo cupos = new CuposEquipo(equipoA, equipoB);
        PlayingPosition pos = jugador.getPlayingPosition();
        Team destino = null;

        switch (pos) {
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
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo arqueros pueden ocupar esta posición");
                }
                if (totalConfirmados >= 16) {
                    destino = cupos.libresArqA() > 0 ? equipoA
                            : cupos.libresArqB() > 0 ? equipoB
                            : null;
                } else {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Espera a que se llenen otros puestos antes de confirmar como arquero");
                }
                break;
        }

        if (destino == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay cupo para tu posición: " + pos);
        }

        ParticipationPlayer part = new ParticipationPlayer();
        part.setJugador(jugador);
        part.setEncuentro(encuentro);
        part.setEquipo(destino);
        part.setAsistenciaConfirmada(true);
        part.setPosicionDeJuego(pos);
        participationRepo.save(part);

        return destino;
    }

    @Override
    public ParticipationPlayer obtenerParticipacionDeJugadorEnMatch(Player jugador, Match match) {
        return participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), match.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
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
                    .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego,
                            Collectors.counting()));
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
            int ocupados = countA.getOrDefault(PlayingPosition.MEDIOCAMPISTA, 0L).intValue();
            return 2 - ocupados;
        }

        int libresArqA() {
            int ocupados = countA.getOrDefault(PlayingPosition.ARQUERO, 0L).intValue();
            return 1 - ocupados;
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
            int ocupados = countB.getOrDefault(PlayingPosition.MEDIOCAMPISTA, 0L).intValue();
            return 2 - ocupados;
        }

        int libresArqB() {
            int ocupados = countB.getOrDefault(PlayingPosition.ARQUERO, 0L).intValue();
            return 1 - ocupados;
        }
    }
}
