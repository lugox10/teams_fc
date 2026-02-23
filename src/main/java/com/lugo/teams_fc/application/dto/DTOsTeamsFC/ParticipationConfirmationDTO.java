package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Data
public class ParticipationConfirmationDTO {

    @NotBlank(message = "La posición es obligatoria")
    private String posicion;

    public ParticipationConfirmationDTO() {}

    public ParticipationConfirmationDTO(String posicion) {
        this.posicion = posicion;
    }

    public PlayingPosition getPlayingPosition() {
        return PlayingPosition.valueOf(posicion.toUpperCase());
    }

    public void setPlayingPosition(PlayingPosition playingPosition) {
        this.posicion = playingPosition.name();
    }

    @Override
    public String toString() {
        return "ParticipationConfirmationDTO{" +
                "posicion='" + posicion + '\'' +
                '}';
    }

}