package com.lugo.teams_fc.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;


public record PersonalDataDTO(
        @NotBlank(message = "Dirección no puede estar vacía")
        String direccion,
        @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
        String telefono,
        @NotBlank @Email(message = "Email inválido")
        String email,
        @NotBlank @Size(min = 4, message = "La contraseña debe tener mínimo 4 caracteres")
        String password,
        @NotBlank(message = "Barrio no puede estar vacío")
        String barrioResidencia,
        @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
        String telefonoEmergencia,
        @Min(value = 1, message = "Edad debe ser mayor a 10")
        int edad,
        @NotBlank(message = "EPS no puede estar vacío")
        String eps
) {}
