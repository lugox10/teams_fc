package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.domain.model.Team;

public interface TeamService {

    /**
     * Asigna al jugador logueado al encuentro actual en uno de los equipos (A o B).
     */
    Team asignarJugadorAlEncuentroDeHoy(String userName);
}
