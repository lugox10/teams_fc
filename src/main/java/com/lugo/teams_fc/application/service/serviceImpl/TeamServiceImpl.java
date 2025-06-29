package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class TeamServiceImpl implements TeamService {

    private final PlayerRepository repositorioJugador;
    private final MatchService servicioEncuentro;
    private final TeamRepository repositorioEquipo;
    private final ParticipationPlayerRepository repositorioParticipacion;

    public TeamServiceImpl(PlayerRepository repositorioJugador,
                           MatchService servicioEncuentro,
                           TeamRepository repositorioEquipo,
                           ParticipationPlayerRepository repositorioParticipacion) {
        this.repositorioJugador = repositorioJugador;
        this.servicioEncuentro = servicioEncuentro;
        this.repositorioEquipo = repositorioEquipo;
        this.repositorioParticipacion = repositorioParticipacion;
    }

    @Override
    @Transactional
    public Team asignarJugadorAlEncuentroDeHoy(String userName) {
        Player jugador = repositorioJugador.findByUserNameIgnoreCase (userName)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        Match encuentro = servicioEncuentro.obtenerEncuentroDeHoyOProximo ()
                .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));

        if (repositorioParticipacion.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId()).isPresent()) {
            throw new RuntimeException("Jugador ya registrado en este encuentro");
        }

        Team equipoA = obtenerOCrearEquipo(encuentro, "A", "EQUIPO A");
        Team equipoB = obtenerOCrearEquipo(encuentro, "B", "EQUIPO B");

        CostoEquipo cupos = calcularCupos(equipoA, equipoB);

        PlayingPosition posicion = jugador.getPlayingPosition();
        Team destino = null;

        if (posicion != PlayingPosition.ARQUERO) {
            destino = elegirEquipoParaPosicion(posicion, cupos);
        }

        if (destino == null && posicion == PlayingPosition.ARQUERO) {
            if (cupos.libresArqA() > 0) destino = equipoA;
            else if (cupos.libresArqB() > 0) destino = equipoB;
        }

        if (destino == null) {
            throw new RuntimeException("No hay cupo disponible para tu posición");
        }

        ParticipationPlayer participacion = new ParticipationPlayer();
        participacion.setJugador(jugador);
        participacion.setEncuentro(encuentro);
        participacion.setEquipo(destino);
        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        repositorioParticipacion.save(participacion);

        return destino;
    }

    @Override
    public ParticipationPlayer obtenerParticipacionDeJugadorEnMatch(Player jugador, Match match) {
        Optional<ParticipationPlayer> p = repositorioParticipacion.findByJugadorIdAndEncuentroId(jugador.getId(), match.getId());
        return p.orElseThrow(() -> new RuntimeException("Participación no encontrada"));
    }

    // ---------- MÉTODOS AUXILIARES ---------- //

    private Team obtenerOCrearEquipo(Match encuentro, String codigo, String nombre) {
        return encuentro.getEquipos().stream()
                .filter(e -> codigo.equals(e.getNombre()))
                .findFirst()
                .orElseGet(() -> {
                    Team nuevo = new Team();
                    nuevo.setNombre(nombre);
                    nuevo.setEncuentro(encuentro);
                    return repositorioEquipo.save(nuevo);
                });
    }

    private CostoEquipo calcularCupos(Team a, Team b) {
        return new CostoEquipo(
                contarPorPosicion(a, PlayingPosition.ARQUERO),
                contarPorDefensas(a),
                contarPorAtacantes(a),
                contarPorPosicion(b, PlayingPosition.ARQUERO),
                contarPorDefensas(b),
                contarPorAtacantes(b),
                a, b
        );
    }

    private int contarPorPosicion(Team equipo, PlayingPosition pos) {
        return (int) equipo.getParticipaciones().stream()
                .filter(p -> pos.equals(p.getPosicionDeJuego()))
                .count();
    }

    private int contarPorDefensas(Team equipo) {
        return (int) equipo.getParticipaciones().stream()
                .filter(p -> List.of(PlayingPosition.DEFENSA, PlayingPosition.MEDIOCAMPISTA).contains(p.getPosicionDeJuego()))
                .count();
    }

    private int contarPorAtacantes(Team equipo) {
        return (int) equipo.getParticipaciones().stream()
                .filter(p -> List.of(PlayingPosition.DELANTERO, PlayingPosition.VOLANTE, PlayingPosition.THE_BEST_PLAYER).contains(p.getPosicionDeJuego()))
                .count();
    }

    private Team elegirEquipoParaPosicion(PlayingPosition posicion, CostoEquipo cupos) {
        switch (posicion) {
            case DEFENSA, MEDIOCAMPISTA -> {
                if (cupos.libresDefA() > 0) return cupos.equipoA();
                if (cupos.libresDefB() > 0) return cupos.equipoB();
            }
            case DELANTERO, VOLANTE, THE_BEST_PLAYER -> {
                if (cupos.libresAtkA() > 0) return cupos.equipoA();
                if (cupos.libresAtkB() > 0) return cupos.equipoB();
            }
        }
        return null;
    }

    // ---------- RECORD PARA CUPOS + EQUIPOS ---------- //

    private record CostoEquipo(
            int arqA, int defA, int atkA,
            int arqB, int defB, int atkB,
            Team equipoA, Team equipoB
    ) {
        int libresArqA() { return 1 - arqA; }
        int libresDefA() { return 4 - defA; }
        int libresAtkA() { return 4 - atkA; }

        int libresArqB() { return 1 - arqB; }
        int libresDefB() { return 4 - defB; }
        int libresAtkB() { return 4 - atkB; }
    }
}
