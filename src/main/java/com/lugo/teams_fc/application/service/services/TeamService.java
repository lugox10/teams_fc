package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;

public interface TeamService {

    /**
     * Asigna al jugador logueado al encuentro actual en uno de los equipos (A o B).
     */
    // Team asignarJugadorAlEncuentroDeHoy(String userName);
    ParticipationPlayer obtenerParticipacionDeJugadorEnMatch(Player jugador, Match match);
}
