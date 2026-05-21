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
        Optional<Match> matchOpt = springDataRepo.findByEstado(EstadoEncuentro.ACTUAL);
        if (matchOpt.isPresent()) {
            return matchOpt;
        }
        // Si no hay ACTUAL, devolvemos un Match "dummy" en memoria (no persiste)
        Match dummy = new Match();
        dummy.setId(null);
        dummy.setJornada("Sin jornada asignada");
        dummy.setFecha(LocalDate.now());
        dummy.setUbicacion("Pendiente de definir");
        dummy.setFotoCancha("/images/default.jpg");
        dummy.setObservaciones("No hay encuentro activo en este momento.");
        dummy.setEquipoA(null);
        dummy.setEquipoB(null);
        return Optional.of(dummy);
    }

    @Override
    public boolean existsById (Long matchId) {
        return false;
    }

    @Override
    public List<Match> findBetweenDatesWithParticipations(LocalDate desde, LocalDate hasta) {
        return springDataRepo.findBetweenDatesWithParticipations(desde, hasta);
    }

    @Override
    public List<Match> findByLeagueId(Long leagueId) {
        return springDataRepo.findByLeagueId(leagueId);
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

    @Override
    public Optional<Match> findByEstadoAndLeagueId(EstadoEncuentro estado, Long leagueId) {
        return springDataRepo.findByEstadoAndLeagueId(estado, leagueId);
    }

    @Override
    public List<Match> findMatchesInWeek(LocalDate start, LocalDate end, Long leagueId) {
        return springDataRepo.findMatchesInWeek(start, end, leagueId);
    }

    @Override
    public List<Match> findBetweenDatesWithParticipations(LocalDate desde, LocalDate hasta, Long leagueId) {
        return springDataRepo.findBetweenDatesWithParticipations(desde, hasta, leagueId);
    }

    @Override
    public long countByLeagueIdAndFechaBetweenAndEstadoNot(Long leagueId, LocalDate start, LocalDate end, EstadoEncuentro estado) {
        return springDataRepo.countByLeagueIdAndFechaBetweenAndEstadoNot(leagueId, start, end, estado);
    }

    @Override
    public List<Match> findByLeagueIdOrderByFechaDesc(Long leagueId) {
        return springDataRepo.findByLeagueIdOrderByFechaDesc(leagueId);
    }

    @Override
    public Optional<Match> findTopByEstadoAndLeagueIdOrderByFechaAsc(EstadoEncuentro estadoEncuentro, Long leagueId) {
        return springDataRepo.findTopByEstadoAndLeagueIdOrderByFechaAsc(estadoEncuentro, leagueId);
    }

    @Override
    public List<Match> findTopNByLeagueIdOrderByFechaDesc(Long leagueId, int n) {
        return springDataRepo.findTopNByLeagueIdOrderByFechaDesc(leagueId, n);
    }

    @Override
    public List<Match> findByLeagueIdAndEstado(Long ligaId, EstadoEncuentro estadoEncuentro) {
        return springDataRepo.findByLeagueIdAndEstado(ligaId, estadoEncuentro);
    }

    @Override
    public List<Match> findByLeagueIdAndEstadoIn(Long leagueId, List<EstadoEncuentro> estados) {
        return springDataRepo.findByLeagueIdAndEstadoIn(leagueId, estados);
    }

}
