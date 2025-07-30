package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStatsDTO {

    private Long id;

    @Schema(description = "Username del jugador")
    private String userName;

    private int totalParticipaciones;
    private int totalGoles;
    private int totalAsistencias;
    private int vecesComoArquero;
    private int partidosGanados;
    private int partidosEmpatados;
    private PlayingPosition posicionMasFrecuente;
    private String posicionPrincipal;
    private int porcentajePosicionPrincipal;
}
