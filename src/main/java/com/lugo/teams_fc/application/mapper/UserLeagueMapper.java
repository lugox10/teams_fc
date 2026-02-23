package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.domain.model.UserLeague;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(componentModel = "spring")
public interface UserLeagueMapper {

    @Mapping(source = "player.id", target = "playerId")
    @Mapping(source = "player.userName", target = "username")
    @Mapping(expression = "java(userLeague.getPlayer().getName() + \" \" + userLeague.getPlayer().getLastName())", target = "fullName")
    @Mapping(source = "role", target = "role")
    @Mapping(source = "joinedAt", target = "joinedAt")
    UserLeagueDTO toDto(UserLeague userLeague);

    List<UserLeagueDTO> toDtoList(List<UserLeague> userLeagues);
}