package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos básicos del jugador para registrar estadísticas")
public class JugadorParaRegistroDTO {

    @Schema(example = "carlos10", description = "Username del jugador")
    private String userName;

    @Schema(example = "Carlos Fernández", description = "Nombre completo del jugador")
    private String nombreCompleto;

    // Cambié a nombres explícitos:
    @Schema(example = "Rodillones", description = "Nombre del equipo asignado")
    private String equipoNombre;

    @Schema(description = "Id del equipo (si aplicable)")
    private Long equipoId;

    @Schema(description = "Posición de juego")
    private PlayingPosition posicionDeJuego;

    private Integer goles;
    private Integer asistencias;
}
