package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.PlayingPosition;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PlayerRankingMapper {

    public static List<PlayerRankingDTO> mapToRankingDTO (List<ParticipationPlayer> participaciones) {
        Map<String, List<ParticipationPlayer>> agrupadasPorJugador = participaciones.stream ().filter (pp -> pp.getJugador () != null && pp.getJugador ().getUserName () != null).collect (Collectors.groupingBy (pp -> pp.getJugador ().getUserName ()));

        return agrupadasPorJugador.entrySet ().stream ().map (entry -> {
            String username = entry.getKey ();
            List<ParticipationPlayer> lista = entry.getValue ();

            int totalGoles = lista.stream ().mapToInt (pp -> pp.getGolesMarcados () != null ? pp.getGolesMarcados () : 0).sum ();
            int totalAsistencias = lista.stream ().mapToInt (pp -> pp.getAsistencias () != null ? pp.getAsistencias () : 0).sum ();
            int totalParticipaciones = lista.size ();

            String posicionFrecuente = lista.stream ().map (ParticipationPlayer :: getPosicionDeJuego).filter (Objects :: nonNull).collect (Collectors.groupingBy (pos -> pos, Collectors.counting ())).entrySet ().stream ().max (Map.Entry.comparingByValue ()).map (e -> e.getKey ().name ()).orElse ("Sin posición");

            return PlayerRankingDTO.builder ().userName (username).totalGoles (totalGoles).totalAsistencias (totalAsistencias).totalParticipaciones (totalParticipaciones).posicionFrecuente (posicionFrecuente).build ();
        }).toList ();
    }
}

