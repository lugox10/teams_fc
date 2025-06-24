package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class MatchDTO {
    private LocalDate fecha;
    private String jornada;
    private EstadoEncuentro estado;
    private String ubicacion;
    private String tipoDeCancha;
    private int duracion;
    private String clima;
}
