package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.JugadorParaRegistroDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;

public class JugadorParaRegistroMapper {

    public static JugadorParaRegistroDTO toDto(ParticipationPlayer player) {
        Player jugador = player.getJugador();
        if (jugador == null) {
            return new JugadorParaRegistroDTO(
                    null,
                    "Jugador no encontrado",
                    "Sin equipo",
                    player.getPosicionDeJuego()
            );
        }
        String userName = jugador.getUserName() != null ? jugador.getUserName() : "Sin username";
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

