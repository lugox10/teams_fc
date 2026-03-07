package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.League;
import com.lugo.teams_fc.domain.model.LeagueVisibility;

import java.util.List;
import java.util.Optional;

public interface LeagueRepository {
    League save(League league);
    Optional<League> findById(Long id);
    List<League> findAll();
    void deleteById(Long id);
    Optional<League> findByName(String name);
    boolean existsByName(String name);


    List<League> findByNameContainingIgnoreCase(String name);

    List<League> findAllByVisibility(LeagueVisibility leagueVisibility);

    List<League> findByNameContainingIgnoreCaseAndVisibility(String query, LeagueVisibility leagueVisibility);

    Optional<League> findByIdWithDetails(Long leagueId);


}