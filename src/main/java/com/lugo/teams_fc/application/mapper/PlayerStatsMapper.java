package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;
import com.lugo.teams_fc.domain.model.PlayerStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PlayerStatsMapper {

    private final PlayerMapper playerMapper; // inyectado (mejor que método estático)

    public PlayerStatsDTO toDTO(PlayerStats stats) {
        if (stats == null) return null;

        var jugador = stats.getJugador();

        PlayerStatsDTO.PlayerStatsDTOBuilder builder = PlayerStatsDTO.builder()
                .id(stats.getId())
                .userName(jugador != null ? jugador.getUserName() : null)
                .totalParticipaciones(stats.getTotalParticipaciones())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .vecesComoArquero(stats.getVecesComoArquero())
                .partidosGanados(stats.getPartidosGanados())
                .partidosEmpatados(stats.getPartidosEmpatados())
                .posicionPrincipal(stats.getPosicionMasFrecuente())
                // photo: null si no existe para que la vista use la imagen por defecto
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

        return PlayerRankingDTO.builder()
                .id(stats.getJugador().getId())
                .userName(stats.getJugador().getUserName())
                .photo(stats.getJugador().getPhoto())
                .totalGoles((long) stats.getTotalGoles())
                .totalAsistencias((long) stats.getTotalAsistencias())
                .totalParticipaciones((long) stats.getTotalParticipaciones())
                .posicionFrecuente(stats.getPosicionMasFrecuente()) // ✅ ENUM
                .puntaje(0L) // luego lo calculamos bien
                .build();
    }


    // helper si querés mostrar "Delantero" en vez de "DELANTERO"
    private String nicePositionName(Enum<?> posicion) {
        if (posicion == null) return "N/A";
        String s = posicion.name().toLowerCase().replace('_',' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
