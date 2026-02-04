package com.lugo.teams_fc.infrastructure.exptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 404 Jugador
public class JugadorNotFoundException extends ResponseStatusException {
    public JugadorNotFoundException(String userName) {
        super(HttpStatus.NOT_FOUND, "Jugador no encontrado: " + userName);
    }
}

