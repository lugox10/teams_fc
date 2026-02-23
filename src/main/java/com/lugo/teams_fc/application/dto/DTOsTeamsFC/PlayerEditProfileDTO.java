package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;
import com.lugo.teams_fc.domain.model.PlayingPosition;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Formulario completo para editar perfil desde REST o WEB")
public class PlayerEditProfileDTO {


    private String name;


    private String lastName;

    @Schema(description = "Ruta o URL de la foto del jugador")
    private String photo;

    private PlayingPosition playingPosition;


    private String direccion;

    @Pattern(regexp = "\\d{10}", message = "El teléfono debe tener exactamente 10 dígitos")
    private String telefono;


    @Email(message = "Formato de correo inválido")
    private String email;


    @Schema(description = "Contraseña nueva del jugador (opcional)", example = "claveSegura123")
    private String nuevaPassword;


    private String barrioResidencia;

    @Pattern(regexp = "\\d{10}", message = "El teléfono de emergencia debe tener exactamente 10 dígitos")
    private String telefonoEmergencia;

    @Min(value = 18, message = "La edad debe ser mayor o igual a 18")
    private int edad;


    private String eps;
}
