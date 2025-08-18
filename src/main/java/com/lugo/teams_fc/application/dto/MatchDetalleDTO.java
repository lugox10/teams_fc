package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

@Data
@Schema(description = "Detalle completo de un partido")
public class MatchDetalleDTO {

    private Long id;
    private LocalDate fecha;
    private String jornada;
    private String ubicacion;
    private String tipoDeCancha;
    private int duracion;
    private String clima;
    private EstadoEncuentro estado;
    private Integer golesEquipoA;
    private Integer golesEquipoB;
    private boolean sinEncuentro = false;
    private LocalTime horaInicio;

    @Schema(description = "Estado actual del partido", example = "FINALIZADO")
    private EstadoEncuentro estadoEncuentro; // ACTUAL, FINALIZADO, CANCELADO

    @NotNull(message = "El equipo A no puede ser nulo")
    private TeamDTO equipoA;

    @NotNull(message = "El equipo B no puede ser nulo")
    private TeamDTO equipoB;

    private int jugadoresConfirmados;

    @Schema(description = "Observaciones generales del partido")
    private String observaciones;

    private String observacionesEquipoA;
    private String observacionesEquipoB;

    @Schema(description = "Cantidad de jugadores por posición")
    private Map<PlayingPosition, Long> cantidadPorPosicion;


}

