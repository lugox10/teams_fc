package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DatosNotificacionJugador {
    private String email;
    private String nombreCompleto;
    private String username;
}