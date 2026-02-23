package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RegistroEstadisticasPorUsernameDTO {

    @NotBlank(message = "El username no puede estar vacío")
    private String userName;

    @Min(value = 0, message = "Los goles no pueden ser negativos")
    private Integer goles;

    @Min(value = 0, message = "Las asistencias no pueden ser negativas")
    private Integer asistencias;

    public RegistroEstadisticasPorUsernameDTO() {}

    public RegistroEstadisticasPorUsernameDTO(String userName, int goles, int asistencias) {
        this.userName = userName;
        this.goles = goles;
        this.asistencias = asistencias;
    }

}
