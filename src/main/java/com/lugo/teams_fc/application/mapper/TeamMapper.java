package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.TeamDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.Team;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TeamMapper {

    public TeamDTO toDTO(Team team, List<ParticipationPlayerDTO> jugadores) {
        if (team == null) return null;

        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setNombre(team.getNombre());
        dto.setObservacionesTeam(team.getObservacionesTeam());
        dto.setResultado(team.getResultado() != null ? team.getResultado() : com.lugo.teams_fc.domain.model.ResultadoEquipo.EMPATE);

        // usamos la lista ya procesada
        dto.setJugadores(jugadores);

        // estadísticas acumuladas (según DTO)
        dto.setTotalGolesMarcados(jugadores.stream().mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum());
        dto.setAsistencias(jugadores.stream().mapToInt(ParticipationPlayerDTO::getAsistencias).sum());
        dto.setGolesRecibidos(team.getGolesRecibidos());
        dto.setPartidosJugados(team.getPartidosJugados());

        return dto;
    }

    public TeamDTO toDTO(Team team) {
        if (team == null) return null;

        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setNombre(team.getNombre());
        dto.setObservacionesTeam(team.getObservacionesTeam());   // ← Agregado
        dto.setResultado(team.getResultado());
        dto.setTotalGolesMarcados(team.getTotalGolesMarcados()); // ← Agregado
        dto.setGolesRecibidos(team.getGolesRecibidos());         // ← Opcional
        dto.setPartidosJugados(team.getPartidosJugados());       // ← Opcional
        return dto;
    }

    public Team toEntity(TeamDTO dto) {
        if (dto == null) return null;

        Team team = new Team();
        team.setId(dto.getId());
        team.setNombre(dto.getNombre());
        team.setObservacionesTeam(dto.getObservacionesTeam());
        team.setResultado(dto.getResultado());
        team.setGolesRecibidos(dto.getGolesRecibidos());
        team.setPartidosJugados(dto.getPartidosJugados());
        return team;
    }
}
