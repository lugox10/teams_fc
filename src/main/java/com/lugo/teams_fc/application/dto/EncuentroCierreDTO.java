package com.lugo.teams_fc.application.dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EncuentroCierreDTO {
    private Long encuentroId;

    @Min (value = 0, message = "Los goles no pueden ser negativos")
    private Integer golesEquipoA;

    @Min(value = 0, message = "Los goles no pueden ser negativos")
    private Integer golesEquipoB;

    @NotEmpty (message = "Debes informar estadísticas de al menos un jugador")
    private List<RegistroEstadisticasPorUsernameDTO> estadisticas;
}
