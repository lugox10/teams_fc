// DataMatchRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DataMatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByFecha (LocalDate fecha);


    // en DataMatchRepository (interface extends JpaRepository<Match, Long>)
    @Query("SELECT m FROM Match m " +
            "LEFT JOIN FETCH m.equipoA a " +
            "LEFT JOIN FETCH m.equipoB b " +
            "WHERE m.fecha BETWEEN :start AND :end " +
            "ORDER BY m.fecha ASC")
    List<Match> findMatchesInWeek(@Param("start") LocalDate start, @Param("end") LocalDate end);

    Optional<Match> findByEstado (EstadoEncuentro estado);

    boolean existsByEstado (EstadoEncuentro estado);

    List<Match> findAll ();

}
