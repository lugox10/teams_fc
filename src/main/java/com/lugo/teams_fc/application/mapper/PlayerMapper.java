package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.RoleType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
@Component
public class PlayerMapper {

    public static PlayerDTO toDTO(Player player) {
        PlayerDTO dto = new PlayerDTO();
        dto.setId(player.getId());
        dto.setUserName(player.getUserName());
        dto.setName(player.getName());
        dto.setLastName(player.getLastName());
        dto.setPhoto(player.getPhoto());
        dto.setPlayingPosition(player.getPlayingPosition());
        dto.setPersonalData(PersonalDataMapper.toDTO(player.getPersonalData()));
        dto.setRegistrationDate(player.getRegistrationDate());
        dto.setRole(player.getRole());
        return dto;
    }

    public static Player toEntity(PlayerDTO dto) {
        return new Player(
                dto.getId(),
                dto.getUserName(),
                dto.getName(),
                dto.getLastName(),
                dto.getPhoto(),
                dto.getPlayingPosition(),
                PersonalDataMapper.toEntity(dto.getPersonalData()),
                dto.getRegistrationDate() != null ? dto.getRegistrationDate() : LocalDateTime.now(),
                RoleType.USER
        );
    }
}
