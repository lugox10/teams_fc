package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "Estado actual de participación del jugador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipationPlayerDTO {//usar este dto para buscar jugadores en la lista de participaciones

    @Schema(description = "ID de la participación")
    private Long id;

    @Schema(description = "ID del jugador")
    private Long jugadorId;

    @Schema(description = "Nombre completo del jugador")
    private String nombreJugador;

    @Schema(description = "Nombre de usuario del jugador")
    private String userName;

    @Schema(description = "ID del encuentro")
    private Long encuentroId;

    @Schema(description = "Nombre de la jornada")
    private String jornada;

    @Schema(description = "Fecha del encuentro (formato dd/MM/yyyy)")
    private String fecha;

    @Schema(description = "Posición de juego confirmada")
    private PlayingPosition posicionDeJuego;

    @Schema(description = "¿Confirmó asistencia?")
    private boolean asistenciaConfirmada;

    @Schema(description = "¿Jugó como arquero?")
    private boolean fueArquero;

    @Schema(description = "Goles marcados por el jugador")
    private Integer golesMarcados;

    @Schema(description = "Asistencias realizadas por el jugador")
    private Integer asistencias;

    @Schema(description = "Nombre del equipo asignado")
    private String nombreEquipo;

    @Schema(description = "¿Participación cancelada?")
    private boolean cancelada;

}
