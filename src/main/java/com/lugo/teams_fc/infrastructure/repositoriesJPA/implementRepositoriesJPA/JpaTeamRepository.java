// JpaTeamRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.Team;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataTeamRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaTeamRepository implements TeamRepository {

    private final DataTeamRepository springDataRepo;

    public JpaTeamRepository(DataTeamRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public Team save (Team team) {
        return springDataRepo.save(team);
    }

    @Override
    public Optional<Team> findById (Long id) {
        return springDataRepo.findById(id);
    }

    @Override
    public List<Team> findByEncuentroId (Long matchId) {
        return springDataRepo.findByEncuentroId(matchId);
    }

    @Override
    public List<Team> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
    }
}
