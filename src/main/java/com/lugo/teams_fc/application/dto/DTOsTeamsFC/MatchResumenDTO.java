
package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.MatchFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "Resumen de un encuentro con datos básicos y equipos")
public class MatchResumenDTO {

    private Long id;

    @Schema(description = "Fecha del partido")
    private LocalDate fecha;

    @Schema(description = "Jornada o número de fecha")
    private String jornada;

    @Schema(description = "Estado actual del partido")
    private EstadoEncuentro estado;

    @Schema(description = "Goles marcados por el Equipo A")
    private Integer golesEquipoA;

    @Schema(description = "Goles marcados por el Equipo B")
    private Integer golesEquipoB;

    @NotNull(message = "El equipo A no puede ser nulo")
    @Schema(description = "Datos del equipo A (nombre, resultado, observaciones)")
    private TeamDTO equipoA;

    @NotNull(message = "El equipo B no puede ser nulo")
    @Schema(description = "Datos del equipo B (nombre, resultado, observaciones)")
    private TeamDTO equipoB;

    @Schema(description = "Cantidad de jugadores confirmados")
    private int jugadoresConfirmados;//total en cantidad de jugadores confiramados

    @Schema(description = "Observaciones generales del match")
    @Column(length = 1000)
    private String observaciones;


    @Schema(description = "Estadísticas del partido")
    private MatchStatsDTO estadisticas;

    private String fotoUrl; // URL completa de la imagen (ya con /uploads/ si aplica)
    private String ubicacion;
    private LocalTime horaInicio;
    private int duracion;
    private String tipoDeCancha;
    private String clima; // opcional
    private MatchFormat matchFormat; // 5v5, 7v7, etc.

    private String fotoUrlThumb;   // 400px
    private String fotoUrlMedium;  // 800px
    private String fotoUrlLarge;   // 1200px
    private String fotoUrlXlarge;  // 1920px


}
