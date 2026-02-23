package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos del jugador")
public class PlayerDTO {

    @Schema(description = "ID del jugador (autogenerado)", example = "1")
    private Long id;

    @NotBlank(message = "Username es obligatorio")
    @Size(min = 4, max = 15)
    @Schema(description = "Nombre de usuario", example = "jugador123")
    private String userName;

    @NotBlank(message = "Nombre es obligatorio")
    @Schema(description = "Nombre del jugador", example = "Carlos")
    private String name;

    @NotBlank(message = "Apellido es obligatorio")
    @Schema(description = "Apellido del jugador", example = "Pérez")
    private String lastName;

    @Schema(description = "Ruta o URL de la foto del jugador", example = "http://.../foto.jpg")
    private String photo;

    @NotNull(message = "Posición es obligatoria")
    @Schema(description = "Posición preferida del jugador", example = "DELANTERO")
    private PlayingPosition playingPosition;

    @Valid
    @NotNull(message = "Datos personales requeridos")
    @Schema(description = "Datos personales del jugador")
    private PersonalDataDTO personalData;

    @Schema(description = "Fecha de registro (generada automáticamente)", example = "2025-06-28T12:34:56")
    private LocalDateTime registrationDate;

    @Schema(description = "Rol del jugador", example = "USER")
    private RoleType role;

    // 🔴 NUEVO CAMPO
    @Schema(description = "ID de la liga principal del jugador", example = "1")
    private Long leagueId;

    public PlayerDTO withId(Long newId) {
        this.id = newId;
        return this;
    }

    public PlayerDTO withPhoto(String photoPath) {
        this.photo = photoPath;
        return this;
    }

    public String getUserName() {
        return userName != null ? userName.trim().toUpperCase() : null;
    }
}