package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;

import java.util.List;

public interface RankingService {
    List<PlayerRankingDTO> obtenerRanking(int top);
    List<PlayerRankingDTO> obtenerTopGoleadores(int top);
    List<PlayerRankingDTO> obtenerTopAsistidores(int top);
    double obtenerPromedioGolesGlobal();
    double obtenerPromedioAsistenciasGlobal();

}
