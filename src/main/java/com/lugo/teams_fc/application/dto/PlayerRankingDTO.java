package com.lugo.teams_fc.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "DTO para rankings de jugadores")
public class PlayerRankingDTO {

    @Schema(description = "Username del jugador", example = "iniesta8")
    private String userName;

    @Schema(description = "Total de asistencias", example = "9")
    private int totalAsistencias;

    @Schema(description = "Total de goles", example = "3")
    private int totalGoles;

    @Schema(description = "Total de participaciones", example = "11")
    private int totalParticipaciones;
}
