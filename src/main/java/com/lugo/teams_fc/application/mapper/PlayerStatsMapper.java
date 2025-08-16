package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.domain.model.PlayerStats;
import org.springframework.stereotype.Component;

@Component
public class PlayerStatsMapper {

    public PlayerStatsDTO toDTO(PlayerStats stats) {
        if (stats == null) return null;

        return PlayerStatsDTO.builder()
                .id(stats.getId())
                .userName(stats.getJugador() != null ? stats.getJugador().getUserName() : null)
                .totalParticipaciones(stats.getTotalParticipaciones())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .vecesComoArquero(stats.getVecesComoArquero())
                .partidosGanados(stats.getPartidosGanados())
                .partidosEmpatados(stats.getPartidosEmpatados())
                .posicionPrincipal(stats.getPosicionMasFrecuente())
                .photo(stats.getJugador() != null && stats.getJugador().getPhoto() != null ? stats.getJugador().getPhoto() : "")
                .jugador(PlayerMapper.toDTO(stats.getJugador()))
                .totalCancelaciones(stats.getCancelaciones() != null ? stats.getCancelaciones() : 0)  // <- Aquí el cambio!
                .build();
    }

    public PlayerRankingDTO toRankingDTO(PlayerStats stats) {
        if (stats == null || stats.getJugador() == null) return null;

        return PlayerRankingDTO.builder()
                .userName(stats.getJugador().getUserName())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .totalParticipaciones(stats.getTotalParticipaciones())
                .build();
    }
}
