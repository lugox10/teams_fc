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

    @Query("""
    select distinct m from Match m
    left join fetch m.equipoA
    left join fetch m.equipoB
    left join fetch m.participaciones p
    left join fetch p.jugador
    where m.fecha between :desde and :hasta
    order by m.fecha asc
""")
    List<Match> findBetweenDatesWithParticipations(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta
    );


    // NUEVO: filtrar por liga
    List<Match> findByLeagueId(Long leagueId);

    Optional<Match> findByEstadoAndLeagueId(EstadoEncuentro estado, Long leagueId);

    @Query("SELECT m FROM Match m " +
            "LEFT JOIN FETCH m.equipoA a " +
            "LEFT JOIN FETCH m.equipoB b " +
            "WHERE m.fecha BETWEEN :start AND :end " +
            "AND m.leagueId = :leagueId " +
            "ORDER BY m.fecha ASC")
    List<Match> findMatchesInWeek(@Param("start") LocalDate start,
                                  @Param("end") LocalDate end,
                                  @Param("leagueId") Long leagueId);

    @Query("""
        select distinct m from Match m
        left join fetch m.equipoA
        left join fetch m.equipoB
        left join fetch m.participaciones p
        left join fetch p.jugador
        where m.fecha between :desde and :hasta
        and m.leagueId = :leagueId
        order by m.fecha asc
    """)
    List<Match> findBetweenDatesWithParticipations(@Param("desde") LocalDate desde,
                                                   @Param("hasta") LocalDate hasta,
                                                   @Param("leagueId") Long leagueId);

    long countByLeagueIdAndFechaBetweenAndEstadoNot(Long leagueId, LocalDate fechaInicio,
                                                    LocalDate fechaFin, EstadoEncuentro estado);

    List<Match> findByLeagueIdOrderByFechaDesc(Long leagueId);

    Optional<Match> findTopByEstadoAndLeagueIdOrderByFechaAsc(EstadoEncuentro estadoEncuentro, Long leagueId);

    @Query(value = "SELECT * FROM match m WHERE m.league_id = :leagueId ORDER BY m.fecha DESC LIMIT :n", nativeQuery = true)
    List<Match> findTopNByLeagueIdOrderByFechaDesc(@Param("leagueId") Long leagueId, @Param("n") int n);

    List<Match> findByLeagueIdAndEstado(Long ligaId, EstadoEncuentro estadoEncuentro);
    @Query("SELECT m FROM Match m WHERE m.leagueId = :leagueId AND m.estado IN :estados")
    List<Match> findByLeagueIdAndEstadoIn(@Param("leagueId") Long leagueId, @Param("estados") List<EstadoEncuentro> estados);
}
