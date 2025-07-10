// ParticipationStatusDTO.java
package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "Estado actual de participación del jugador")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParticipationStatusDTO {

    @Schema(description = "Indica si el jugador ya está confirmado", example = "true")
    private boolean confirmado;

    @Schema(description = "Nombre del equipo asignado", example = "Los Titanes")
    private String equipo;

    @Schema(description = "Posición de juego asignada", example = "DELANTERO")
    private PlayingPosition posicion;

    @Schema(description = "ID del encuentro", example = "4")
    private Long encuentroId;

   // @Schema(description = "ID del jugador", example = "123")
   // private Long jugadorId;
   //
   // @Schema(description = "Nombre del jugador", example = "Juan Pérez")
   // private Player username;
}
