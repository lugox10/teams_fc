package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerStatsDTO;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayingPosition;

import java.util.List;

public interface PlayerStatsService {

    PlayerStatsDTO obtenerStatsPorUsername(String username);

    List<PlayerStatsDTO> listarStatsDeTodosLosJugadores();

    List<PlayerRankingDTO> obtenerRankingPorAsistencias();

    List<PlayerRankingDTO> obtenerRankingPorGoles ();

    double obtenerPromedioGolesGlobal();

    double obtenerPromedioAsistenciasGlobal();

    List<String> generarFrasesDeRetroalimentacion(PlayerStatsDTO stats);

    void registrarParticipacion(Player jugador, Long leagueId, PlayingPosition posicion);

    void registrarCancelacion(Player jugador, Long leagueId, PlayingPosition posicion);

}
