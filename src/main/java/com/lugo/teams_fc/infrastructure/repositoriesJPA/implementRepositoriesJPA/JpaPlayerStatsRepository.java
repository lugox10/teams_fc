// JpaPlayerStatsRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataPlayerStatsRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaPlayerStatsRepository implements PlayerStatsRepository {

    private final DataPlayerStatsRepository springDataRepo;

    public JpaPlayerStatsRepository(DataPlayerStatsRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public PlayerStats save (PlayerStats stats) {
        return springDataRepo.save(stats);
    }

    @Override
    public Optional<PlayerStats> findByJugadorId (Long playerId) {
        return springDataRepo.findByJugadorId(playerId);
    }
}
