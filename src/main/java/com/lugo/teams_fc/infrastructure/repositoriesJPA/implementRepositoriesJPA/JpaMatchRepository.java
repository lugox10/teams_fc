package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataMatchRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaMatchRepository implements MatchRepository {

    private final DataMatchRepository springDataRepo;

    public JpaMatchRepository(DataMatchRepository springDataRepo) {
        this.springDataRepo = springDataRepo;
    }

    @Override
    public Match save(Match match) {
        return springDataRepo.save(match);
    }

    @Override
    public Optional<Match> findById(Long id) {
        return springDataRepo.findById(id);
    }

    @Override
    public Optional<Match> findByFecha(LocalDate fecha) {
        return springDataRepo.findByFecha(fecha);
    }

    @Override
    public List<Match> findMatchesInWeek(LocalDate start, LocalDate end) {
        return springDataRepo.findMatchesInWeek(start, end);
    }

    @Override
    public Optional<Match> findCurrentMatch() {
        return springDataRepo.findByEstado(EstadoEncuentro.ACTUAL); // O usar CURRENT_DATE
    }

    @Override
    public List<Match> findAll() {
        return springDataRepo.findAll();
    }

    @Override
    public void deleteById(Long id) {
        springDataRepo.deleteById(id);
    }

    @Override
    public Optional<Match> findByEstado(EstadoEncuentro estado) {
        return springDataRepo.findByEstado(estado);
    }

    @Override
    public boolean existsByEstado(EstadoEncuentro estado) {
        return springDataRepo.existsByEstado(estado);
    }

}
