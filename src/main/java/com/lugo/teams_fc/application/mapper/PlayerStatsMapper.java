package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerStatsDTO;
import com.lugo.teams_fc.domain.model.PlayerStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PlayerStatsMapper {

    private final PlayerMapper playerMapper; // inyectado

    public PlayerStatsDTO toDTO(PlayerStats stats) {
        if (stats == null) return null;

        var jugador = stats.getJugador();

        String posicionPrincipal = stats.getPosicionMasFrecuente() != null
                ? nicePositionName(stats.getPosicionMasFrecuente())
                : null;

        PlayerStatsDTO.PlayerStatsDTOBuilder builder = PlayerStatsDTO.builder()
                // .id(stats.getId())  // ← ELIMINADO porque stats.getId() es PlayerStatsId
                .userName(jugador != null ? jugador.getUserName() : null)
                .totalParticipaciones(stats.getTotalParticipaciones())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .vecesComoArquero(stats.getVecesComoArquero())
                .partidosGanados(stats.getPartidosGanados())
                .partidosEmpatados(stats.getPartidosEmpatados())
                .posicionPrincipal(posicionPrincipal)
                .porcentajePosicionPrincipal(0)
                .photo(jugador != null ? jugador.getPhoto() : null)
                .jugador(jugador != null ? playerMapper.toDTO(jugador) : null)
                .totalCancelaciones(Optional.ofNullable(stats.getCancelaciones()).orElse(0));

        return builder.build();
    }

    public PlayerRankingDTO toRankingDTO(PlayerStats stats) {
        if (stats == null || stats.getJugador() == null) {
            return PlayerRankingDTO.builder()
                    .userName("N/A")
                    .totalGoles(0L)
                    .totalAsistencias(0L)
                    .totalParticipaciones(0L)
                    .posicionFrecuente(null)
                    .puntaje(0L)
                    .build();
        }

        long goles = stats.getTotalGoles();
        long asist = stats.getTotalAsistencias();
        long puntaje = goles * 4 + asist * 3; // fórmula

        return PlayerRankingDTO.builder()
                .id(stats.getJugador().getId())
                .userName(stats.getJugador().getUserName())
                .photo(stats.getJugador().getPhoto())
                .totalGoles(goles)
                .totalAsistencias(asist)
                .totalParticipaciones((long) stats.getTotalParticipaciones())
                .posicionFrecuente(stats.getPosicionMasFrecuente())
                .puntaje(puntaje)
                .build();
    }

    private String nicePositionName(Enum<?> posicion) {
        if (posicion == null) return null;
        String s = posicion.name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
