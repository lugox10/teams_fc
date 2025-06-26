package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.domain.model.Match;

public class MatchMapper {

    public static MatchDTO toDto(Match match) {
        MatchDTO dto = new MatchDTO();
        dto.setFecha(match.getFecha());
        dto.setJornada (match.getJornada ());
        dto.setEstado(match.getEstado());
        dto.setUbicacion(match.getUbicacion());
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setClima(match.getClima());
        return dto;
    }

    public static Match toEntity(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setEstado(dto.getEstado());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        return match;
    }
}
