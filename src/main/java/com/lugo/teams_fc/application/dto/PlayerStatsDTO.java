package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Estadísticas completas del jugador")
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
    private String photo; // asegúrate que exista
    @Schema(description = "Jugador asociado a estas estadísticas")
    private PlayerDTO jugador;

    private PlayingPosition posicionPrincipal;
    private double porcentajePosicionPrincipal;

    @Schema(description = "Promedio de asistencia del jugador (en %)")
    private double porcentajeAsistencia;

    @Schema(description = "Promedio global de goles por jugador")
    private double promedioGlobalGoles;

    @Schema(description = "Promedio global de asistencias por jugador")
    private double promedioGlobalAsistencias;

    @Schema(description = "Frase de retroalimentación sobre goles recientes")
    private String mensajeRachaGoles;

    @Schema(description = "Frase de retroalimentación sobre asistencias recientes")
    private String mensajeRachaAsistencias;

    @Schema(description = "Cantidad de partidos recientes en los que hizo gol")
    private int partidosRecientesConGol;

    @Schema(description = "Cantidad de partidos recientes sin gol")
    private int partidosRecientesSinGoles;

    @Schema(description = "Cantidad de partidos recientes en los que dio asistencia")
    private int partidosRecientesConAsistencia;

    @Schema(description = "Cantidad de partidos recientes sin asistencia")
    private int partidosRecientesSinAsistencias;

    @Schema(description = "Cantidad de cancelaciones de asistencia")
    private int totalCancelaciones;

    @Schema(description = "Estado de participación del jugador en el próximo encuentro")
    private ParticipationStatusDTO participationStatus;
}
