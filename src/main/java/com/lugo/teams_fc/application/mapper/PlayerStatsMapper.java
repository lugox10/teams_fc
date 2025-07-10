package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.domain.model.PlayerStats;
import org.springframework.stereotype.Component;

@Component
public class PlayerStatsMapper {

    public PlayerStatsDTO toDTO(PlayerStats stats) {
        PlayerStatsDTO dto = new PlayerStatsDTO();
        dto.setId(stats.getId());
        dto.setUserName(stats.getJugador().getUserName());
        dto.setTotalParticipaciones(stats.getTotalParticipaciones());
        dto.setTotalGoles(stats.getTotalGoles());
        dto.setTotalAsistencias(stats.getTotalAsistencias());
        dto.setVecesComoArquero(stats.getVecesComoArquero());
        dto.setPartidosGanados(stats.getPartidosGanados());
        dto.setPartidosEmpatados(stats.getPartidosEmpatados());
        dto.setPosicionMasFrecuente(stats.getPosicionMasFrecuente());
        return dto;
    }

    public PlayerRankingDTO toRankingDTO(PlayerStats stats) {
        return PlayerRankingDTO.builder()
                .userName(stats.getJugador().getUserName())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .totalParticipaciones(stats.getTotalParticipaciones())
                .build();
    }

}
