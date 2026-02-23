package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Team;

import java.util.List;
import java.util.Optional;

public interface TeamRepository {
    Team save (Team team);

    Optional<Team> findById (Long id);

    List<Team> findByEncuentroId (Long matchId);
    List<Team> findByLeagueId(Long leagueId);
}
