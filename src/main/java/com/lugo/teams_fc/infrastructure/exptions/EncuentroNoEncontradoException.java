package com.lugo.teams_fc.infrastructure.exptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 404 Encuentro
public class EncuentroNoEncontradoException extends ResponseStatusException {
    public EncuentroNoEncontradoException() {
        super(HttpStatus.NOT_FOUND, "No hay encuentro programado para hoy");
    }
}
