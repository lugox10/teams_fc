package com.lugo.teams_fc.infrastructure.exptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 400 Encuentro cerrado
public class EncuentroCerradoException extends ResponseStatusException {
    public EncuentroCerradoException(Long matchId) {
        super(HttpStatus.BAD_REQUEST, "El encuentro " + matchId + " ya está cerrado");
    }
}
