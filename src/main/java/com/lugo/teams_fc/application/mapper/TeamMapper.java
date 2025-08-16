package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.TeamDTO;
import com.lugo.teams_fc.domain.model.ResultadoEquipo;
import com.lugo.teams_fc.domain.model.Team;
import org.springframework.stereotype.Component;

@Component
public class TeamMapper {
    public TeamDTO toDTO(Team team) {
        if (team == null) return null;

        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setNombre(team.getNombre());
        dto.setObservacionesTeam(team.getObservacionesTeam());
        dto.setResultado(team.getResultado() != null ? team.getResultado() : ResultadoEquipo.EMPATE);
        return dto;
    }

    public Team toEntity(TeamDTO dto) {
        if (dto == null) return null;
        Team team = new Team();
        team.setId(dto.getId());
        team.setNombre(dto.getNombre());
        team.setObservacionesTeam(dto.getObservacionesTeam());
        team.setResultado(dto.getResultado());
        return team;
    }


}
