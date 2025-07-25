package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
@AllArgsConstructor
@Schema(description = "Datos básicos del jugador para registrar estadísticas")
public class JugadorParaRegistroDTO {

    @Schema(example = "carlos10", description = "Username del jugador")
    private String userName;

    @Schema(example = "Carlos Fernández", description = "Nombre completo del jugador")
    private String nombreCompleto;

    @Schema(example = "Rodillones", description = "Equipo asignado")
    private String equipo;

    @Schema(description = "Posición de juego")
    private PlayingPosition posicionDeJuego;


}
