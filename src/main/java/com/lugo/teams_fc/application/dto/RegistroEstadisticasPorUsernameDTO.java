package com.lugo.teams_fc.application.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RegistroEstadisticasPorUsernameDTO {

    @NotBlank(message = "El username no puede estar vacío")
    private String username;

    @Min(value = 0, message = "Los goles no pueden ser negativos")
    private int goles;

    @Min(value = 0, message = "Las asistencias no pueden ser negativas")
    private int asistencias;

    public RegistroEstadisticasPorUsernameDTO() {}

    public RegistroEstadisticasPorUsernameDTO(String username, int goles, int asistencias) {
        this.username = username;
        this.goles = goles;
        this.asistencias = asistencias;
    }

}
