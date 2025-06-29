package com.lugo.teams_fc.application.dto;

import jakarta.validation.constraints.NotBlank;

public class ParticipationConfirmationDTO {

    @NotBlank(message = "La posición es obligatoria")
    private String posicion;

    public ParticipationConfirmationDTO() {}

    public ParticipationConfirmationDTO(String posicion) {
        this.posicion = posicion;
    }

    public String getPosicion() {
        return posicion;
    }

    public void setPosicion(String posicion) {
        this.posicion = posicion;
    }
}
