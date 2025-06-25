package com.lugo.teams_fc.application.dto;

public record PlayerStatUpdatePorUsernameDTO(
        String username,
        Long matchId,
        int goles,
        int asistencias
) {}

