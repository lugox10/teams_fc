package com.lugo.teams_fc.application.dto;

public record PersonalDataDTO(
        String direccion,
        int telefono,
        String email,
        String password,
        String barrioResidencia,
        int contactoEmergencia,
        int edad,
        String eps
) {}
