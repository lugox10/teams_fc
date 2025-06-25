package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.domain.model.Team;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamServiceDistribution {

    public int contarPorPosicion(Team equipo,  PlayingPosition posicionDeJuego) {
        int contador = 0;
        List<ParticipationPlayer> participaciones = equipo.getParticipaciones();
        for (ParticipationPlayer participo : participaciones) {
            if (participo.getPosicionDeJuego () == posicionDeJuego) {
                contador++;
            }
        }
        return contador;
    }

    public int contarPorDefensas(Team equipo) {
        int contador = 0;
        for (ParticipationPlayer participo : equipo.getParticipaciones()) {
            PlayingPosition pos = participo.getPosicionDeJuego ();
            if (pos == PlayingPosition.DEFENSA || pos == PlayingPosition.MEDIOCAMPISTA) {
                contador++;
            }
        }
        return contador;
    }

    public int contarPorAtacantes(Team equipo) {
        int contador = 0;
        for (ParticipationPlayer participo: equipo.getParticipaciones()) {
            PlayingPosition pos = participo.getPosicionDeJuego ();
            if (pos == PlayingPosition.MEDIOCAMPISTA || pos == PlayingPosition.THE_BEST_PLAYER || pos == PlayingPosition.DELANTERO) {
                contador++;
            }
        }
        return contador;
    }
}
