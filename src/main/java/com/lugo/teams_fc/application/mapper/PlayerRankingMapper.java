package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class PlayerRankingMapper {

    public static List<PlayerRankingDTO> mapToRankingDTO(List<ParticipationPlayer> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<ParticipationPlayer>> agrupadas = participaciones.stream()
                .filter(pp -> pp.getJugador() != null && pp.getJugador().getId() != null)
                .collect(Collectors.groupingBy(pp -> pp.getJugador().getId()));

        List<PlayerRankingDTO> ranking = new ArrayList<>();

        for (Map.Entry<Long, List<ParticipationPlayer>> e : agrupadas.entrySet()) {
            Long playerId = e.getKey();
            List<ParticipationPlayer> lista = e.getValue();

            String username = lista.get(0).getJugador().getUserName();
            String photo = lista.get(0).getJugador().getPhoto();

            if (photo != null) {
                photo = photo.replaceFirst("^/uploads/", "");   // quita el prefijo si existe
                photo = photo.replaceFirst("^uploads/", "");    // quita si viene sin /
            }


            int totalGoles = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getGolesMarcados()).orElse(0))
                    .sum();

            int totalAsistencias = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getAsistencias()).orElse(0))
                    .sum();

            int totalParticipaciones = lista.size();

            Map<PlayingPosition, Long> counts = lista.stream()
                    .map(ParticipationPlayer::getPosicionDeJuego)
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(p -> p, Collectors.counting()));

            PlayingPosition posicionFrecuente = null;
            int vecesEnPosicion = 0;

            if (!counts.isEmpty()) {
                Map.Entry<PlayingPosition, Long> max = counts.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .get();
                posicionFrecuente = max.getKey();
                vecesEnPosicion = max.getValue().intValue();
            }

            int puntaje = totalGoles * 4 + totalAsistencias * 3;

            PlayerRankingDTO dto = PlayerRankingDTO.builder()
                    .id(playerId)
                    .userName(username)
                    .photo(photo)
                    .totalGoles((long) totalGoles)
                    .totalAsistencias((long) totalAsistencias)
                    .totalParticipaciones((long) totalParticipaciones)
                    .posicionFrecuente(posicionFrecuente)
                    .vecesEnPosicionFrecuente(vecesEnPosicion)
                    .puntaje((long) puntaje)
                    .build();

            ranking.add(dto);
        }

        // ✅ ORDENAR UNA SOLA VEZ, AL FINAL
        ranking.sort(Comparator.comparingLong(PlayerRankingDTO::getPuntaje).reversed());

        return ranking;
    }
}
