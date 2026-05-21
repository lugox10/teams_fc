package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatchRepository {

    Match save (Match match);

    Optional<Match> findById (Long id);

    Optional<Match> findByFecha (LocalDate fecha);

    List<Match> findAll ();

    void deleteById (Long id);

    Optional<Match> findByEstado (EstadoEncuentro estado);

    boolean existsByEstado (EstadoEncuentro estado);

    List<Match> findMatchesInWeek (LocalDate start, LocalDate end);

    @Query ("SELECT m FROM Match m WHERE m.fecha = CURRENT_DATE")
    Optional<Match> findCurrentMatch ();

    boolean existsById (Long matchId);

    List<Match> findBetweenDatesWithParticipations(LocalDate desde, LocalDate hasta);

    List<Match> findByLeagueId(Long leagueId);
    Optional<Match> findByEstadoAndLeagueId(EstadoEncuentro estado, Long leagueId);
    List<Match> findMatchesInWeek(LocalDate start, LocalDate end, Long leagueId);
    List<Match> findBetweenDatesWithParticipations(LocalDate desde, LocalDate hasta, Long leagueId);

    long countByLeagueIdAndFechaBetweenAndEstadoNot(Long leagueId, LocalDate fechaInicio,
                                                    LocalDate fechaFin, EstadoEncuentro estadoExcluido);

    List<Match> findByLeagueIdOrderByFechaDesc(Long leagueId);


    Optional<Match> findTopByEstadoAndLeagueIdOrderByFechaAsc(EstadoEncuentro estadoEncuentro, Long leagueId);

    List<Match> findTopNByLeagueIdOrderByFechaDesc(Long leagueId, int n);

    List<Match> findByLeagueIdAndEstado(Long ligaId, EstadoEncuentro estadoEncuentro);
    List<Match> findByLeagueIdAndEstadoIn(Long leagueId, List<EstadoEncuentro> estados);
}
