package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class MatchDTO {
    private LocalDate fecha;
    private String jornada;
    private String ubicacion;
    private String tipoDeCancha;
    private Integer duracion;
    private String clima;
    private EstadoEncuentro estado; // Opcional en creación, obligatorio en actualización
    // Getters y setters
}

