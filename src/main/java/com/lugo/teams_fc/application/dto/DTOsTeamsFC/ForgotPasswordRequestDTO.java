// DTO para solicitar recuperación (SOLO email)
package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;


@Data
public class ForgotPasswordRequestDTO {
    @NotBlank(message = "Email es requerido")
    @Email(message = "Debe ser un email válido")
    private String email;
}