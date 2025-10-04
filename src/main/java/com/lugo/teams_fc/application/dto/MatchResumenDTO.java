
package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.application.dto.TeamDTO;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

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

}
