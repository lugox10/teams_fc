package com.lugo.teams_fc.application.dto;

import lombok.Data;

@Data
public class RespuestaConvocatoriaDTO {
    private String token;
    private String accion; // "INVITADO", "MIEMBRO", "CANCELAR"
}