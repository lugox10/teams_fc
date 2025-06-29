package com.lugo.teams_fc.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos personales del jugador")
public class PersonalDataDTO {

    @NotBlank(message = "Dirección no puede estar vacía")
    @Schema(description = "Dirección del jugador", example = "Cra 10 #20-30")
    private String direccion;

    @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
    @Schema(description = "Teléfono personal", example = "3001234567")
    private String telefono;

    @NotBlank
    @Email(message = "Email inválido")
    @Schema(description = "Correo electrónico", example = "jugador@mail.com")
    private String email;

    @NotBlank
    @Size(min = 4, message = "La contraseña debe tener mínimo 4 caracteres")
    @Schema(description = "Contraseña de acceso", example = "clave123")
    private String password;

    @NotBlank(message = "Barrio no puede estar vacío")
    @Schema(description = "Barrio de residencia", example = "San José")
    private String barrioResidencia;

    @Size(min = 10, max = 10, message = "El número debe tener exactamente 10 dígitos")
    @Schema(description = "Teléfono de emergencia", example = "3116547890")
    private String telefonoEmergencia;

    @Min(value = 10, message = "Edad debe ser mayor a 10")
    @Schema(description = "Edad del jugador", example = "22")
    private int edad;

    @NotBlank(message = "EPS no puede estar vacío")
    @Schema(description = "Entidad promotora de salud", example = "Sura")
    private String eps;
}
