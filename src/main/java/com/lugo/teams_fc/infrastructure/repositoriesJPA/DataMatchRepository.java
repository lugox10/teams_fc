// DataMatchRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Optional;

public interface DataMatchRepository extends JpaRepository<Match, Long> {
    Optional<Match> findFirstByFechaBetweenOrderByFechaDesc(LocalDate startOfWeek, LocalDate endOfWeek);
    Optional<Match> findByFecha(LocalDate fecha);
    @Query ("SELECT m FROM Match m WHERE m.fecha BETWEEN :start AND :end")
    Optional<Match> findCurrentWeekMatch(LocalDate start, LocalDate end);
}
