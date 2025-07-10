package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.JugadorParaRegistroDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;

public class JugadorParaRegistroMapper {

    public static JugadorParaRegistroDTO toDto(ParticipationPlayer player) {
        Player jugador = player.getJugador();
        String nombreCompleto = jugador.getName () + " " + jugador.getLastName ();
        String equipo = player.getEquipo() != null ? player.getEquipo().getNombre() : "Sin equipo";

        return new JugadorParaRegistroDTO(
                jugador.getUserName(),
                nombreCompleto,
                equipo,
                player.getPosicionDeJuego()
        );
    }
}

