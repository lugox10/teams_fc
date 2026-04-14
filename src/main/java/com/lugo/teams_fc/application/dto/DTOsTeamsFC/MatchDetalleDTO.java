package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.MatchFormat;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
    private LocalTime horaInicio;
    private String fotoCancha;

    @Schema(description = "Estado actual del partido", example = "FINALIZADO")
    private String resumenResultado;

    @NotNull(message = "El equipo A no puede ser nulo")
    @Schema(description = "Datos del equipo A (nombre, resultado, observaciones)")
    private TeamDTO equipoA;
    @NotNull(message = "El equipo B no puede ser nulo")
    @Schema(description = "Datos del equipo B (nombre, resultado, observaciones)")
    private TeamDTO equipoB;

    @Schema(description = "Cantidad total de jugadores confirmados")
    private int jugadoresConfirmados;

    @Schema(description = "Observaciones generales del partido")
    @Column(length = 1000)
    private String observaciones;


    @Schema(description = "Cantidad de jugadores por posición")
    private Map<PlayingPosition, Long> cantidadPorPosicion;

    @Schema(description = "Listado de participaciones confirmadas")
    private List<ParticipationPlayerDTO> jugadores;

    @Schema(description = "Jugadores agrupados por equipo")
    private Map<String, List<ParticipationPlayerDTO>> jugadoresPorEquipo;

    private MatchFormat matchFormat;

    private String fotoUrlThumb;
    private String fotoUrlMedium;
    private String fotoUrlLarge;
    private String fotoUrlXlarge;


}
