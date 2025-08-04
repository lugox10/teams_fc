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
        dto.setUserName(stats.getJugador().getUserName());// ← AQUI se setea la foto
        dto.setTotalParticipaciones(stats.getTotalParticipaciones());
        dto.setTotalGoles(stats.getTotalGoles());
        dto.setTotalAsistencias(stats.getTotalAsistencias());
        dto.setVecesComoArquero(stats.getVecesComoArquero());
        dto.setPartidosGanados(stats.getPartidosGanados());
        dto.setPartidosEmpatados(stats.getPartidosEmpatados());
        dto.setPosicionPrincipal(stats.getPosicionMasFrecuente());
        dto.setJugador(PlayerMapper.toDTO(stats.getJugador()));

        dto.setPhoto(
                stats.getJugador() != null && stats.getJugador().getPhoto() != null
                        ? stats.getJugador().getPhoto()
                        : ""
        );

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


