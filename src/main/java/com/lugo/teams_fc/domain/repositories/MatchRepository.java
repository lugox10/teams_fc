// MatchRepository.java
package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Match;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatchRepository {

    Match save(Match match);

    Optional<Match> findById(Long id);

    Optional<Match> findByFecha(LocalDate fecha);

    Optional<Match> findMatchesInWeek(LocalDate start, LocalDate end);

    List<Match> findAll();

    void deleteById(Long id);
}
