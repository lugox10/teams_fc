package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class EncuentroCierreDTO {

    private Long encuentroId;

    @Min(value = 0, message = "Los goles no pueden ser negativos")
    private Integer golesEquipoA;

    @Min(value = 0, message = "Los goles no pueden ser negativos")
    private Integer golesEquipoB;

    private String observacionesGenerales;

    private String observacionesEquipoA;
    private String observacionesEquipoB;

    @NotEmpty(message = "Debes informar estadísticas de al menos un jugador")
    private List<@Valid RegistroEstadisticasPorUsernameDTO> estadisticas = new ArrayList<> ();



}
