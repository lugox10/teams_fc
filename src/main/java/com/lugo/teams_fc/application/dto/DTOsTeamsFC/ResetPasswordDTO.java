// DTO para resetear contraseña con token
package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;


@Data
public class ResetPasswordDTO {
    @NotBlank(message = "Token es requerido")
    private String token;

    @NotBlank(message = "Nueva contraseña es requerida")
    @Size(min = 4, max = 20, message = "Contraseña debe tener 4-20 caracteres")
    private String newPassword;

    @NotBlank(message = "Confirmar contraseña es requerido")
    private String confirmPassword;
}