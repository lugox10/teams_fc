package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.time.format.DateTimeFormatter;

public class ParticipationPlayerMapper {

    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static ParticipationPlayerDTO toDTO(ParticipationPlayer participacion) {
        if (participacion == null) return null;

        ParticipationPlayerDTO dto = new ParticipationPlayerDTO();

        dto.setId(participacion.getId());
        dto.setAsistenciaConfirmada(participacion.isAsistenciaConfirmada());
        dto.setFueArquero(participacion.isFueArquero());
        dto.setPosicionDeJuego(participacion.getPosicionDeJuego());
        dto.setGolesMarcados(participacion.getGolesMarcados());
        dto.setAsistencias(participacion.getAsistencias());
        dto.setCancelada(participacion.isCancelada());

        if (participacion.getJugador() != null) {
            dto.setJugadorId(participacion.getJugador().getId());
            dto.setUserName(participacion.getJugador().getUserName());
            dto.setNombreJugador(participacion.getJugador().getName() + " " + participacion.getJugador().getLastName());
        }

        if (participacion.getEncuentro() != null) {
            dto.setEncuentroId(participacion.getEncuentro().getId());
            dto.setJornada(participacion.getEncuentro().getJornada());
            dto.setFecha(participacion.getEncuentro().getFecha().format(FECHA_FORMATTER));
        }

        if (participacion.getEquipo() != null) {
            dto.setNombreEquipo(participacion.getEquipo().getNombre());
        }

        return dto;
    }
}
