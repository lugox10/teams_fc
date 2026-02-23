package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Ranking de jugadores con estadísticas clave")
public class PlayerRankingDTO {
    private Long id;
    private String userName;
    private String photo; // ruta relativa (ej: uploads/...)
    private Long totalGoles;
    private Long totalAsistencias;
    private Long totalParticipaciones;
    private Long puntaje;
    private Integer vecesEnPosicionFrecuente;
    private PlayingPosition posicionFrecuente;


}
