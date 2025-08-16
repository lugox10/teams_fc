package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.ResultadoEquipo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO para representar un equipo")
public class TeamDTO {
    private Long id;
    private String nombre;
    private String observacionesTeam;
    private ResultadoEquipo resultado;
}
