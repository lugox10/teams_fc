package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchStatsDTO {
    private int totalGoles;
    private int totalAsistencias;

    // goleador
    private String goleadorUser;
    private String goleadorNombre;
    private int goleadorGoles;

    // asistidor
    private String asistidorUser;
    private String asistidorNombre;
    private int asistidorAsistencias;
}
