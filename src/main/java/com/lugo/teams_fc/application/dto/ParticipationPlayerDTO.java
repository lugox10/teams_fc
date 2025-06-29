package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
@Schema(description = "Información detallada de la participación de un jugador en un encuentro")
public class ParticipationPlayerDTO {

    @Schema(description = "ID único de la participación")
    private Long id;

    @Schema(description = "Indica si el jugador confirmó su asistencia")
    private boolean asistenciaConfirmada;

    @Schema(description = "Indica si jugó como arquero")
    private boolean fueArquero;

    @Schema(
            description = "Posición en la que jugó el jugador durante el encuentro. " +
                    "Consulta las posiciones disponibles en el endpoint `/api/posiciones`.",
            example = "DEFENSA"
    )
    private PlayingPosition posicionDeJuego;

    @Schema(description = "Cantidad de goles marcados por el jugador", example = "2")
    private int golesMarcados;

    @Schema(description = "Cantidad de asistencias realizadas por el jugador", example = "1")
    private int asistencias;

    @Schema(description = "ID del jugador")
    private Long jugadorId;

    @Schema(description = "Nombre de usuario del jugador", example = "jugador123")
    private String userName;

    @Schema(description = "Nombre completo del jugador", example = "Juan Pérez")
    private String nombreJugador;

    @Schema(description = "ID del encuentro")
    private Long encuentroId;

    @Schema(description = "Nombre o código de la jornada", example = "Jornada 5")
    private String jornada;

    @Schema(description = "Fecha del encuentro (formato YYYY-MM-DD)", example = "2025-06-30")
    private String fecha;
}
