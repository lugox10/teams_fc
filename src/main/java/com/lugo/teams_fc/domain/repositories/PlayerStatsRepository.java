package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerStatsRepository {
    PlayerStats save (PlayerStats stats);
    Optional<Player> findByUserName(String userName);
    Optional<PlayerStats> findByJugador(Player jugador);
    Optional<PlayerStats> findByJugadorId (Long playerId);
    List<PlayerStats> listarTodos();


    List<PlayerStats> findAll();


    Optional<PlayerStats> findByJugadorIdAndLeagueId(Long jugadorId, Long leagueId);
    List<PlayerStats> findByLeagueId(Long leagueId);


}
