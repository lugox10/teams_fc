package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.UserLeague;
import com.lugo.teams_fc.domain.model.UserLeagueId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface UserLeagueRepository {
    UserLeague save(UserLeague userLeague);
    Optional<UserLeague> findById(UserLeagueId id);
    List<UserLeague> findByPlayerId(Long playerId);
    List<UserLeague> findByLeagueId(Long leagueId);
    boolean existsByPlayerIdAndLeagueId(Long playerId, Long leagueId);
    Optional<UserLeague> findByPlayerIdAndLeagueId(Long playerId, Long leagueId);
    void delete(UserLeague userLeague);
    long countByLeagueId(Long leagueId);
    boolean existsByPlayerIdAndLeagueIdAndRole(Long playerId, Long leagueId, String role);
    long countByLeagueIdAndRole(Long leagueId, String role);

    List<UserLeague> findByLeagueIdWithPlayer(Long leagueId);
    Page<UserLeague> findByLeagueIdWithPlayer(Long leagueId, Pageable pageable);
    boolean existsAdminByEmailAndLeagueId(Long leagueId, String email);
    boolean existsByPlayerId(Long id);


    Optional<UserLeague> findFirstByPlayerIdAndRole(Long playerId, String role);
}