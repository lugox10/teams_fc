package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.TeamDTO;
import com.lugo.teams_fc.domain.model.Team;
import org.springframework.stereotype.Component;

@Component
public class TeamMapper {

    public TeamDTO toDTO(Team team) {
        if (team == null) {
            return null;
        }

        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setNombre(team.getNombre());
        dto.setObservations(team.getObservaciones());
        dto.setResultado(team.getResultado());

        return dto;
    }

    // Si más adelante querés hacer el reverso (DTO → Entity), podés agregar esto:
    public Team toEntity(TeamDTO dto) {
        if (dto == null) {
            return null;
        }

        Team team = new Team();
        team.setId(dto.getId());
        team.setNombre(dto.getNombre());
        team.setObservaciones(dto.getObservations());
        team.setResultado(dto.getResultado());

        return team;
    }
}
