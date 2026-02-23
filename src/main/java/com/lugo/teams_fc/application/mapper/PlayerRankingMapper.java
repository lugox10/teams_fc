package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class PlayerRankingMapper {

    public static List<PlayerRankingDTO> fromParticipations(List<ParticipationPlayer> participaciones) {

        if (participaciones == null || participaciones.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<ParticipationPlayer>> porJugador = participaciones.stream()
                .filter(pp -> pp.getJugador() != null && pp.getJugador().getId() != null)
                .collect(Collectors.groupingBy(pp -> pp.getJugador().getId()));

        List<PlayerRankingDTO> resultado = new ArrayList<>();

        for (var entry : porJugador.entrySet()) {

            List<ParticipationPlayer> lista = entry.getValue();
            var jugador = lista.get(0).getJugador();

            int totalGoles = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getGolesMarcados()).orElse(0))
                    .sum();

            int totalAsistencias = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getAsistencias()).orElse(0))
                    .sum();

            int totalParticipaciones = lista.size();

            Map<PlayingPosition, Long> posiciones = lista.stream()
                    .map(ParticipationPlayer::getPosicionDeJuego)
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(p -> p, Collectors.counting()));

            PlayingPosition posicionFrecuente = null;
            int vecesEnPosicionFrecuente = 0;

            if (!posiciones.isEmpty()) {
                var max = posiciones.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .get();
                posicionFrecuente = max.getKey();
                vecesEnPosicionFrecuente = max.getValue().intValue();
            }

            String photo = jugador.getPhoto();
            if (photo != null) {
                photo = photo.replaceFirst("^/uploads/", "");
                photo = photo.replaceFirst("^uploads/", "");
            }

            int puntaje = totalGoles * 4 + totalAsistencias * 3;

            resultado.add(
                    PlayerRankingDTO.builder()
                            .id(jugador.getId())
                            .userName(jugador.getUserName())
                            .photo(photo)
                            .totalGoles((long) totalGoles)
                            .totalAsistencias((long) totalAsistencias)
                            .totalParticipaciones((long) totalParticipaciones)
                            .posicionFrecuente(posicionFrecuente)
                            .vecesEnPosicionFrecuente(vecesEnPosicionFrecuente)
                            .puntaje((long) puntaje)
                            .build()
            );
        }

        return resultado;
    }
}

