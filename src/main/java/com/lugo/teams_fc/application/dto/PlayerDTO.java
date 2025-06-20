package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;

import java.time.LocalDateTime;

public record PlayerDTO(
        Long id,
        String userName,
        String name,
        String lastName,
        String photo,
        PlayingPosition playingPosition,
        PersonalDataDTO personalData,
        LocalDateTime registrationDate,
        RoleType role
) {}
