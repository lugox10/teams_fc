package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Getter
@Setter
@Schema(description = "Datos personales del jugador")
public class PersonalDataDTO {

    @NotBlank
    @Schema(description = "Dirección del jugador", example = "Cra 10 #20-30")
    private String direccion;

    @NotBlank
    @Size(min = 7, max = 10, message = "El número debe tener exactamente 10 dígitos")
    @Schema(description = "Teléfono personal", example = "3001234567")
    private String telefono;

    @NotBlank
    @Email(message = "Email inválido")
    @Schema(description = "Correo electrónico", example = "jugador@mail.com")
    @Column(unique = true, nullable = false)
    private String email;


    @NotBlank
    @Size(min = 4, message = "La contraseña debe tener mínimo 4 caracteres")
    @Schema(description = "Contraseña de acceso", example = "clave123")
    private String password;

    @NotBlank(message = "Barrio no puede estar vacío")
    @Schema(description = "Barrio de residencia", example = "San José")
    private String barrioResidencia;

    @NotBlank
    @Size(min = 7, max = 10, message = "El número debe tener exactamente 10 dígitos")
    @Schema(description = "Teléfono de emergencia", example = "3116547890")
    private String telefonoEmergencia;


    @NotNull(message = "La edad es obligatoria")
    @Min(value = 18, message = "Debes ser mayor de edad")
    @Max(value = 80, message = "Edad fuera de rango")
    private Integer edad;


    @NotBlank(message = "EPS no puede estar vacío")
    @Schema(description = "Entidad promotora de salud", example = "Sura")
    private String eps;

    private boolean termsAccepted;

    @Column(name = "terms_accepted_at", nullable = true)
    private LocalDateTime termsAcceptedAt;

    private String resetToken;
    private LocalDateTime tokenExpiration;
}
