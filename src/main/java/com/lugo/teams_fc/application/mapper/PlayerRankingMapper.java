package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayingPosition;

import java.util.*;
import java.util.stream.Collectors;

public class PlayerRankingMapper {

    public static List<PlayerRankingDTO> mapToRankingDTO(List<ParticipationPlayer> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, List<ParticipationPlayer>> agrupadasPorJugador = participaciones.stream()
                .filter(pp -> pp.getJugador() != null && pp.getJugador().getUserName() != null)
                .collect(Collectors.groupingBy(pp -> pp.getJugador().getUserName()));

        List<PlayerRankingDTO> ranking = agrupadasPorJugador.entrySet().stream().map(entry -> {
            String username = entry.getKey();
            List<ParticipationPlayer> lista = entry.getValue();

            int totalGoles = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getGolesMarcados()).orElse(0))
                    .sum();

            int totalAsistencias = lista.stream()
                    .mapToInt(pp -> Optional.ofNullable(pp.getAsistencias()).orElse(0))
                    .sum();

            int totalParticipaciones = lista.size();

            String posicionFrecuente = lista.stream()
                    .map(ParticipationPlayer::getPosicionDeJuego)
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(pos -> pos, Collectors.counting()))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey().name())
                    .orElse("N/A");

            int puntaje = totalGoles * 4 + totalAsistencias * 3;

            PlayerRankingDTO dto = PlayerRankingDTO.builder()
                    .userName(username)
                    .totalGoles(totalGoles)
                    .totalAsistencias(totalAsistencias)
                    .totalParticipaciones(totalParticipaciones)
                    .posicionFrecuente(posicionFrecuente)
                    .puntaje(puntaje)
                    .build();

            return dto;
        }).collect(Collectors.toList());

        // Ordenar por puntaje descendente
        List<PlayerRankingDTO> sorted = ranking.stream()
                .sorted(Comparator.comparingInt((PlayerRankingDTO p) -> Optional.ofNullable(p.getPuntaje()).orElse(0)).reversed())
                //.limit(10) // descomenta si querés devolver solo top-10 desde el mapper
                .collect(Collectors.toList());

        return sorted;
    }
}
