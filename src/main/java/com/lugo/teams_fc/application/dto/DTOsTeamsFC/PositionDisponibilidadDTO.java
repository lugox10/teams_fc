package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Schema(description = "DTO que representa una posición, su disponibilidad y la cantidad total de cupos")
@Data
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PositionDisponibilidadDTO {

    @Schema(description = "Nombre de la posición", example = "DEFENSA")
    private String posicion;

    @Schema(description = "Cantidad total de cupos para esta posición", example = "4")
    private int total;

    @Schema(description = "Cantidad de cupos ocupados para esta posición", example = "1")
    private int ocupados;

    @Schema(description = "Cantidad de cupos disponibles para esta posición", example = "3")
    private int disponibles;
}
