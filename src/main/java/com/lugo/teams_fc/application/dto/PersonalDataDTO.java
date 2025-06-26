package com.lugo.teams_fc.application.dto;

import jakarta.validation.constraints.*;

public record PersonalDataDTO(
        @NotBlank(message = "Dirección no puede estar vacía")
        String direccion,
        @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
        String telefono,
        @NotBlank @Email(message = "Email inválido")
        String email,
        @NotBlank @Size(min = 6, message = "La contraseña debe tener mínimo 6 caracteres")
        String password,
        @NotBlank(message = "Barrio no puede estar vacío")
        String barrioResidencia,
        @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
        String telefonoEmergencia,
        @Min(value = 1, message = "Edad debe ser mayor a 0")
        int edad,
        @NotBlank(message = "EPS no puede estar vacío")
        String eps
) {}
