package com.lugo.teams_fc.infrastructure.exptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 409 Ya asignado
public class JugadorYaAsignadoException extends ResponseStatusException {
    public JugadorYaAsignadoException(String userName) {
        super(HttpStatus.CONFLICT, "Jugador ya asignado: " + userName);
    }
}
