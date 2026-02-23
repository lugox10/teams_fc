package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.League;

import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataLeagueRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaLeagueRepository implements LeagueRepository {

    private final DataLeagueRepository springDataRepo;

    public JpaLeagueRepository(DataLeagueRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public League save(League league) {
        return springDataRepo.save(league);
    }

    @Override
    public Optional<League> findById(Long id) {
        return springDataRepo.findById(id);
    }

    @Override
    public List<League> findAll() {
        return springDataRepo.findAll();
    }

    @Override
    public void deleteById(Long id) {
        springDataRepo.deleteById(id);
    }

    @Override
    public Optional<League> findByName(String name) {
        return springDataRepo.findByName(name);
    }

    @Override
    public boolean existsByName(String name) {
        return springDataRepo.existsByName(name);
    }
}