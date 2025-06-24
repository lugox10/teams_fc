package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TeamServiceImpl implements TeamService {

    private final PlayerRepository repositorioJugador;
    private final MatchService servicioEncuentro;
    private final TeamRepository repositorioEquipo;
    private final ParticipationPlayerRepository repositorioParticipacion;
    private final TeamServiceDistribution distribuidor;

    public TeamServiceImpl(
            PlayerRepository repositorioJugador,
            MatchService servicioEncuentro,
            TeamRepository repositorioEquipo,
            ParticipationPlayerRepository repositorioParticipacion,
            TeamServiceDistribution distribuidor
    ) {
        this.repositorioJugador = repositorioJugador;
        this.servicioEncuentro = servicioEncuentro;
        this.repositorioEquipo = repositorioEquipo;
        this.repositorioParticipacion = repositorioParticipacion;
        this.distribuidor = distribuidor;
    }

    @Override
    public Team asignarJugadorAlEncuentroDeHoy(String userName) {
        Player jugador = repositorioJugador.findByUserName(userName)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        Match encuentro = servicioEncuentro.obtenerOCrearEncuentroDeHoy();

        for (ParticipationPlayer p : encuentro.getParticipaciones()) {
            if (p.getJugador().getId().equals(jugador.getId())) {
                throw new RuntimeException("Este jugador ya está asignado a este encuentro");
            }
        }

        List<Team> equipos = encuentro.getEquipos();
        Team equipoA = equipos.stream().filter(e -> "A".equals(e.getNombre())).findFirst().orElse(null);
        Team equipoB = equipos.stream().filter(e -> "B".equals(e.getNombre())).findFirst().orElse(null);

        if (equipoA == null) {
            equipoA = new Team();
            equipoA.setNombre("A");
            equipoA.setEncuentro(encuentro);
            equipoA = repositorioEquipo.save(equipoA);
        }

        if (equipoB == null) {
            equipoB = new Team();
            equipoB.setNombre("B");
            equipoB.setEncuentro(encuentro);
            equipoB = repositorioEquipo.save(equipoB);
        }


        int arqA = distribuidor.contarPorPosicion(equipoA, PlayingPosition.ARQUERO);
        int defA = distribuidor.contarPorDefensas(equipoA);
        int atkA = distribuidor.contarPorAtacantes(equipoA);

        int arqB = distribuidor.contarPorPosicion(equipoB, PlayingPosition.ARQUERO);
        int defB = distribuidor.contarPorDefensas(equipoB);
        int atkB = distribuidor.contarPorAtacantes(equipoB);

        PlayingPosition posicion = jugador.getPlayingPosition();
        Team destino = null;

        switch (posicion) {
            case ARQUERO -> {
                if (arqA < 1) destino = equipoA;
                else if (arqB < 1) destino = equipoB;
            }
            case DEFENSA, MEDIOCAMPISTA -> {
                if (defA < 4) destino = equipoA;
                else if (defB < 4) destino = equipoB;
            }
            case VOLANTE, THE_BEST_PLAYER , DELANTERO -> {
                if (atkA < 4) destino = equipoA;
                else if (atkB < 4) destino = equipoB;
            }
        }

        if (destino == null) {
            throw new RuntimeException("No hay cupo disponible para tu posición");
        }

        ParticipationPlayer participacion = new ParticipationPlayer();
        participacion.setJugador(jugador);
        participacion.setEncuentro(encuentro);
        participacion.setEquipo(destino);
        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego (posicion);

        repositorioParticipacion.save(participacion);

        return destino;
    }


    public ParticipationPlayer obtenerParticipacionDeJugadorEnMatch(Player jugador, Match match) {
        Long jugadorId = jugador.getId();
        Long matchId = match.getId();

        ParticipationPlayer participacion = repositorioParticipacion.findByJugadorIdAndEncuentroId(jugadorId, matchId);

        if (participacion != null) {
            return participacion;
        } else {
            throw new RuntimeException("Participación no encontrada");
        }
    }


}
