package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.PlayerStats;

import java.util.Optional;

public interface PlayerStatsRepository {
    PlayerStats save (PlayerStats stats);

    Optional<PlayerStats> findByJugadorId (Long playerId);
}
