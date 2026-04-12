package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CurrentMatchStatusDTO {
    private boolean isActive;                 // true si está ACTUAL
    private EstadoEncuentro estado;           // ACTUAL, PENDIENTE, null
    private Long matchId;                     // id del partido (puede ser null)
    private String mensajeInformativo;        // texto listo para mostrar
}