package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.domain.model.League;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LeagueMapper {

    @Mapping(source = "createdBy.id", target = "createdById")
    @Mapping(source = "createdBy.userName", target = "createdByUsername")
    @Mapping(source = "visibility", target = "visibility")
    @Mapping(target = "plan", expression = "java(league.getCurrentPlan())")
    @Mapping(target = "trial", ignore = true)
    @Mapping(target = "trialEndDate", ignore = true)
    LeagueDTO toDto(League league);
}