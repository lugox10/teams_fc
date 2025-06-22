package com.lugo.teams_fc.application.dto;

import jakarta.validation.constraints.*;

public record PersonalDataDTO(
        @NotBlank(message = "Dirección no puede estar vacía")
        String direccion,
        @Min(value = 1000000, message = "Teléfono inválido")
        int telefono,
        @NotBlank @Email(message = "Email inválido")
        String email,
        @NotBlank @Size(min = 6, message = "La contraseña debe tener mínimo 6 caracteres")
        String password,
        @NotBlank(message = "Barrio no puede estar vacío")
        String barrioResidencia,
        @Min(value = 1000000, message = "Contacto de emergencia inválido")
        int contactoEmergencia,
        @Min(value = 1, message = "Edad debe ser mayor a 0")
        int edad,
        @NotBlank(message = "EPS no puede estar vacío")
        String eps
) {}
