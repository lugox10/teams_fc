package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.JugadorParaRegistroDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;

import java.util.Optional;

public class JugadorParaRegistroMapper {

    public static JugadorParaRegistroDTO toDto(ParticipationPlayer participation) {

        if (participation == null) {
            return new JugadorParaRegistroDTO(
                    null,
                    "Jugador no encontrado",
                    "Sin equipo",
                    null,
                    null,
                    0,
                    0
            );
        }

        Player jugador = participation.getJugador();
        if (jugador == null) {
            return new JugadorParaRegistroDTO(
                    null,
                    "Jugador no encontrado",
                    participation.getEquipo() != null
                            ? Optional.ofNullable(participation.getEquipo().getNombre()).orElse("Sin equipo")
                            : "Sin equipo",
                    participation.getEquipo() != null ? participation.getEquipo().getId() : null,
                    participation.getPosicionDeJuego(),
                    participation.getGolesMarcados() == null ? 0 : participation.getGolesMarcados(),
                    participation.getAsistencias() == null ? 0 : participation.getAsistencias()
            );
        }

        String userName = Optional.ofNullable(jugador.getUserName()).orElse("sin-username");
        String nombre = Optional.ofNullable(jugador.getName()).orElse("");
        String lastName = Optional.ofNullable(jugador.getLastName()).orElse("");
        String nombreCompleto = (nombre + " " + lastName).trim();
        if (nombreCompleto.isEmpty()) nombreCompleto = userName;

        String equipoNombre = participation.getEquipo() != null
                ? Optional.ofNullable(participation.getEquipo().getNombre()).orElse("")
                : "";

        Long equipoId = participation.getEquipo() != null
                ? participation.getEquipo().getId()
                : null;

        return new JugadorParaRegistroDTO(
                userName,
                nombreCompleto,
                equipoNombre,
                equipoId,
                participation.getPosicionDeJuego(),
                participation.getGolesMarcados() == null ? 0 : participation.getGolesMarcados(),
                participation.getAsistencias() == null ? 0 : participation.getAsistencias()
        );
    }
}