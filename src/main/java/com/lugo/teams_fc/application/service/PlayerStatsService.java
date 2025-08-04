package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.dto.PlayerStatsDTO;

import java.util.List;

public interface PlayerStatsService {

    PlayerStatsDTO obtenerStatsPorUsername(String username);

    List<PlayerStatsDTO> listarStatsDeTodosLosJugadores();

    List<PlayerRankingDTO> obtenerRankingPorAsistencias();

    List<PlayerRankingDTO> obtenerRankingPorGoles ();

    double obtenerPromedioGolesGlobal();

    double obtenerPromedioAsistenciasGlobal();

    List<String> generarFrasesDeRetroalimentacion(PlayerStatsDTO stats);

}
