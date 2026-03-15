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
public class PlayerDTO {

    private Long id;

    private String userName;


    // Nombre: solo letras (incluyendo acentos y ñ), sin espacios, 3-15 caracteres
    @Pattern(regexp = "^[\\p{L}]{3,15}$",
            message = "El nombre solo puede contener letras, sin espacios")
    private String name;

    // Apellido: igual que nombre
    @Pattern(regexp = "^[\\p{L}]{3,15}$",
            message = "El apellido solo puede contener letras, sin espacios")
    private String lastName;

    private String photo;

    @NotNull(message = "Posición es obligatoria")
    private PlayingPosition playingPosition;

    @Valid
    @NotNull(message = "Datos personales requeridos")
    private PersonalDataDTO personalData;

    private LocalDateTime registrationDate;

    private RoleType role;

    private Long leagueId;

    // Método para normalizar el username (trim y uppercase) – ya lo tienes
    public String getUserName() {
        return userName != null ? userName.trim().toUpperCase() : null;
    }

    // Si quieres aplicar trim también en el setter, puedes hacerlo manualmente:
    public void setUserName(String userName) {
        this.userName = userName != null ? userName.trim() : null;
    }
}