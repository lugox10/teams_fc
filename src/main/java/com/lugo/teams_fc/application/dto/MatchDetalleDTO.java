package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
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

    @Schema(description = "Cantidad total de jugadores confirmados")
    private int jugadoresConfirmados;

    @Schema(description = "Cantidad de jugadores por posición")
    private Map<PlayingPosition, Long> cantidadPorPosicion;

    @Schema(description = "Listado de participaciones confirmadas")
    private List<ParticipationPlayerDTO> jugadores;
}
