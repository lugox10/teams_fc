package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record PlayerDTO(
        Long id,

        @NotBlank(message = "Username es obligatorio")
        String userName,

        @NotBlank(message = "Name es obligatorio")
        String name,

        @NotBlank(message = "LastName es obligatorio")
        String lastName,

        // foto opcional
        String photo,

        @NotNull(message = "Posición es obligatoria")
        PlayingPosition playingPosition,

        @Valid
        @NotNull(message = "PersonalData es obligatorio")
        PersonalDataDTO personalData,

        LocalDateTime registrationDate,

        @NotNull(message = "Rol es obligatorio")
        RoleType role
) {
    public PlayerDTO withId(Long newId) {
        return new PlayerDTO(
                newId,
                this.userName,
                this.name,
                this.lastName,
                this.photo,
                this.playingPosition,
                this.personalData,
                this.registrationDate,
                this.role
        );
    }

    public PlayerDTO withPhoto(String photoPath) {
        return new PlayerDTO(
                this.id,
                this.userName,
                this.name,
                this.lastName,
                photoPath,
                this.playingPosition,
                this.personalData,
                this.registrationDate,
                this.role
        );
    }
}
