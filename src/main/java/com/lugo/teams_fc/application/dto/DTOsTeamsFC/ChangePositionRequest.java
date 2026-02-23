package com.lugo.teams_fc.application.dto.DTOsTeamsFC;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;


@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ChangePositionRequest {
    private String nuevaPosicion; // valor del enum PlayingPosition
}