package com.lugo.teams_fc.application.dto;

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
    private Long totalGoles;
    private Long totalAsistencias;
    private Long totalParticipaciones;
    private int vecesEnPosicionFrecuente;
    private PlayingPosition posicionFrecuente;
    // dentro de PlayerRankingDTO
    private Long puntaje; // agrega este campo

    // Constructor requerido por la JPQL
    public PlayerRankingDTO(String userName,
                            Long totalAsistencias,
                            Long totalGoles,
                            Long totalParticipaciones,
                            PlayingPosition posicionFrecuente,
                            Long puntaje) {
        this.userName = userName;
        this.totalAsistencias = totalAsistencias;
        this.totalGoles = totalGoles;
        this.totalParticipaciones = totalParticipaciones;
        this.posicionFrecuente = posicionFrecuente;
        this.puntaje = puntaje;

    }

}
