package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import lombok.Data;

@Data
public class ParticipationPlayerDTO {

    private Long id;
    private boolean asistenciaConfirmada;
    private boolean fueArquero;
    private PlayingPosition posicionJugó;
    private int golesMarcados;
    private int asistencias;

    private Long jugadorId;
    private String userName;
    private String nombreJugador;

    private Long encuentroId;
    private String jornada;
    private String fecha;
}
