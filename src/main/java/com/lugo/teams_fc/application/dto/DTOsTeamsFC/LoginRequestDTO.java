package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "Credenciales de acceso para iniciar sesión")
@Data
public class LoginRequestDTO {

    @Schema(description = "Nombre de usuario del jugador", example = "jugador123")
    @NotBlank(message = "Tu Alias de Usuario o Emal es obligatorio")
    private String username;

    @Schema(description = "Contraseña asociada al jugador", example = "claveSegura123")
    @NotBlank(message = "La contraseña es obligatoria")
    private String password;
}
