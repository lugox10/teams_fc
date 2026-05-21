package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerRankingDTO;

import java.util.List;

public interface RankingService {
    List<PlayerRankingDTO> obtenerRanking(int top);
    List<PlayerRankingDTO> obtenerRanking(int top, Long leagueId); // nuevo
    List<PlayerRankingDTO> obtenerTopGoleadores(int top);
    List<PlayerRankingDTO> obtenerTopGoleadores(int top, Long leagueId); // nuevo
    List<PlayerRankingDTO> obtenerTopAsistidores(int top);
    List<PlayerRankingDTO> obtenerTopAsistidores(int top, Long leagueId); // nuevo
}
