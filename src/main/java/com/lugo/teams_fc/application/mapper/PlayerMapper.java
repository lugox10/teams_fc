package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerDTO;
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
        dto.setLeagueId(player.getLeagueId()); // <-- NUEVO
        return dto;
    }

    public static Player toEntity(PlayerDTO dto, Long leagueId) {
        return Player.builder()
                .id(dto.getId())
                .userName(dto.getUserName())
                .name(dto.getName())
                .lastName(dto.getLastName())
                .photo(dto.getPhoto())
                .playingPosition(dto.getPlayingPosition())
                .personalData(PersonalDataMapper.toEntity(dto.getPersonalData()))
                .registrationDate(dto.getRegistrationDate() != null ? dto.getRegistrationDate() : LocalDateTime.now())
                .role(RoleType.USER)
                .leagueId(leagueId)
                .build();
    }
}