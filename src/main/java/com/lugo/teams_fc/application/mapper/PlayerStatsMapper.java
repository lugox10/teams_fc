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
        if (stats == null || stats.getJugador() == null || stats.getJugador().getUserName() == null) {
            // devolver DTO mínimo en vez de null (reduce chequeos en servicios/vistas)
            return PlayerRankingDTO.builder()
                    .userName("N/A")
                    .totalGoles(Optional.ofNullable(stats).map(PlayerStats::getTotalGoles).orElse(0))
                    .totalAsistencias(Optional.ofNullable(stats).map(PlayerStats::getTotalAsistencias).orElse(0))
                    .totalParticipaciones(Optional.ofNullable(stats).map(PlayerStats::getTotalParticipaciones).orElse(0))
                    .posicionFrecuente(Optional.ofNullable(stats).map(PlayerStats::getPosicionMasFrecuente).map(Enum::name).orElse("N/A"))
                    .puntaje(0)
                    .build();
        }

        return PlayerRankingDTO.builder()
                .userName(stats.getJugador().getUserName())
                .totalGoles(stats.getTotalGoles())
                .totalAsistencias(stats.getTotalAsistencias())
                .totalParticipaciones(stats.getTotalParticipaciones())
                .posicionFrecuente(stats.getPosicionMasFrecuente() != null ? stats.getPosicionMasFrecuente().name() : "N/A")
                .puntaje(0) // si querés calcular puntaje aquí, hacelo
                .build();
    }

    // helper si querés mostrar "Delantero" en vez de "DELANTERO"
    private String nicePositionName(Enum<?> posicion) {
        if (posicion == null) return "N/A";
        String s = posicion.name().toLowerCase().replace('_',' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
