package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.UserLeague;
import com.lugo.teams_fc.domain.model.UserLeagueId;

import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataUserLeagueRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaUserLeagueRepository implements UserLeagueRepository {

    private final DataUserLeagueRepository springDataRepo;

    public JpaUserLeagueRepository(DataUserLeagueRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public UserLeague save(UserLeague userLeague) {
        return springDataRepo.save(userLeague);
    }

    @Override
    public Optional<UserLeague> findById(UserLeagueId id) {
        return springDataRepo.findById(id);
    }

    @Override
    public List<UserLeague> findByPlayerId(Long playerId) {
        return springDataRepo.findByPlayerId(playerId);
    }

    @Override
    public List<UserLeague> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
    }

    @Override
    public boolean existsByPlayerIdAndLeagueId(Long playerId, Long leagueId) {
        return springDataRepo.existsByPlayerIdAndLeagueId(playerId, leagueId);
    }

    @Override
    public Optional<UserLeague> findByPlayerIdAndLeagueId(Long playerId, Long leagueId) {
        return springDataRepo.findByPlayerIdAndLeagueId(playerId, leagueId);
    }

    @Override
    public void delete(UserLeague userLeague) {
        springDataRepo.delete(userLeague);
    }

    // NUEVO
    @Override
    public long countByLeagueId(Long leagueId) {
        return springDataRepo.countByLeagueId(leagueId);
    }

    @Override
    public boolean existsByPlayerIdAndLeagueIdAndRole(Long playerId, Long leagueId, String role) {
        return springDataRepo.existsByPlayerIdAndLeagueIdAndRole(playerId, leagueId, role);
    }

    @Override
    public long countByLeagueIdAndRole(Long leagueId, String role) {
        return springDataRepo.countByLeagueIdAndRole(leagueId, role);
    }

    @Override
    public List<UserLeague> findByLeagueIdWithPlayer(Long leagueId) {
        return springDataRepo.findByLeagueIdWithPlayer(leagueId);
    }

    @Override
    public Page<UserLeague> findByLeagueIdWithPlayer(Long leagueId, Pageable pageable) {
        return springDataRepo.findByLeagueIdWithPlayer(leagueId, pageable);
    }

    @Override
    public boolean existsAdminByEmailAndLeagueId(Long leagueId, String email) {
        return springDataRepo.existsAdminByEmailAndLeagueId(leagueId, email);
    }

    @Override
    public boolean existsByPlayerId(Long id) {
        return springDataRepo.existsByPlayerId(id);
    }

    @Override
    public Optional<UserLeague> findFirstByPlayerIdAndRole(Long playerId, String role) {
        return springDataRepo.findFirstByPlayerIdAndRole(playerId, role);
    }
}