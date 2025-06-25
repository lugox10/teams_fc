package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.RoleType;

import java.time.LocalDateTime;

public class PlayerMapper {

    public static PlayerDTO toDTO(Player player) {
        return new PlayerDTO(
                player.getId(),
                player.getUserName(),
                player.getName(),
                player.getLastName(),
                player.getPhoto(),
                player.getPlayingPosition(),
                PersonalDataMapper.toDTO(player.getPersonalData()),
                player.getRegistrationDate(),
                player.getRole()
        );
    }

    public static Player toEntity(PlayerDTO dto) {
        return new Player(
                dto.id(),
                dto.userName(),
                dto.name(),
                dto.lastName(),
                dto.photo(),
                dto.playingPosition(),
                PersonalDataMapper.toEntity(dto.personalData()),
                dto.registrationDate() != null ? dto.registrationDate() : LocalDateTime.now(),
                RoleType.USER // ✅ Siempre será USER al registrarse
        );
    }
}
