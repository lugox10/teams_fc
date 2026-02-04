package com.lugo.teams_fc.infrastructure.exptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 409 Cupo agotado
public class CupoAgotadoException extends ResponseStatusException {
    public CupoAgotadoException(String message) {
        super(HttpStatus.CONFLICT, message);

    }

}
