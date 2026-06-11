package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DataParticipationPlayerRepository extends JpaRepository<ParticipationPlayer, Long> {

    List<ParticipationPlayer> findByJugadorId(Long jugadorId);

    List<ParticipationPlayer> findByEncuentroId(Long encuentroId);

    ParticipationPlayer findByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    long countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(Long encuentroId, Long equipoId);

    Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserNameIgnoreCase(Long encuentroId, String username);

    List<ParticipationPlayer> findTop5ByJugador_IdOrderByEncuentro_FechaDesc(Long jugadorId);

    @Query("SELECT COUNT(DISTINCT p.encuentro.id) FROM ParticipationPlayer p")
    long countTotalEncuentrosConParticipaciones();

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalse(Long jugadorId, Long encuentroId);

    List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalse(Long encuentroId);

    List<ParticipationPlayer> findAllByCanceladaFalse();


    List<ParticipationPlayer> findByJugadorIdAndCanceladaFalse(Long id);


    Optional<ParticipationPlayer> findTopByJugadorIdOrderByEncuentro_FechaDesc(Long id);

    @Query("select p from ParticipationPlayer p " +
            "left join fetch p.equipo e " +
            "left join fetch p.encuentro en " +
            "left join fetch p.jugador j " +
            "where j.id = :jugadorId and en.id = :encuentroId")
    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(@Param("jugadorId") Long jugadorId, @Param("encuentroId") Long encuentroId);

    @Query("select p from ParticipationPlayer p " +
            "left join fetch p.equipo e " +
            "left join fetch p.encuentro en " +
            "left join fetch p.jugador j " +
            "where j.id = :jugadorId and en.id = :encuentroId and p.cancelada = false")
    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalseFetch(@Param("jugadorId") Long jugadorId, @Param("encuentroId") Long encuentroId);

    // en DataParticipationPlayerRepository (o tu interface repository)
    List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(Long encuentroId);

    @Query("SELECT p FROM ParticipationPlayer p " +
            "JOIN FETCH p.encuentro e " +
            "WHERE p.jugador.userName = :username " +
            "AND p.pagaraDespues = true AND p.confirmadoPorAdmin = false " +
            "AND e.estado = 'FINALIZADO'")
    List<ParticipationPlayer> findDeudasPendientesByUsername(@Param("username") String username);

    // Obtiene todas las deudas pendientes de una liga específica
    @Query("SELECT p FROM ParticipationPlayer p " +
            "JOIN FETCH p.encuentro e " +
            "JOIN FETCH p.jugador j " +   // ← Agrega esta línea
            "WHERE p.leagueId = :leagueId " +
            "AND p.pagaraDespues = true " +
            "AND p.confirmadoPorAdmin = false " +
            "AND e.estado = 'FINALIZADO'")
    List<ParticipationPlayer> findDeudasPendientesByLeague(@Param("leagueId") Long leagueId);

    // Cuenta cuántas deudas pendientes tiene un jugador (para el bloqueo)
    @Query("SELECT COUNT(p) FROM ParticipationPlayer p " +
            "JOIN p.encuentro e " +
            "WHERE p.jugador.id = :jugadorId " +
            "AND p.pagaraDespues = true " +
            "AND p.confirmadoPorAdmin = false " +
            "AND e.estado = 'FINALIZADO'")
    int countDeudasPendientesByJugador(@Param("jugadorId") Long jugadorId);

    @Query("SELECT DISTINCT p.jugador FROM ParticipationPlayer p WHERE p.pagaraDespues = true AND p.confirmadoPorAdmin = false AND p.encuentro.estado = 'FINALIZADO'")
    List<Player> findDeudores();

    // NUEVO: filtrar por liga
    List<ParticipationPlayer> findByLeagueId(Long leagueId);
    @Query("SELECT COUNT(DISTINCT p.encuentro.id) FROM ParticipationPlayer p WHERE p.leagueId = :leagueId")
    long countDistinctEncuentrosByLeagueId(@Param("leagueId") Long leagueId);

    List<ParticipationPlayer> findByJugadorIdAndLeagueIdAndCanceladaFalse(Long jugadorId, Long leagueId);

    List<ParticipationPlayer> findTop5ByJugadorIdAndLeagueIdOrderByEncuentroFechaDesc(Long jugadorId, Long leagueId);

    Object countByEncuentroIdAndAsistenciaConfirmadaTrue(Long id);


    List<ParticipationPlayer> findAllByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    // Cuenta partidos en los que el jugador anotó al menos un gol (cancelada = false)
    @Query("SELECT COUNT(p) FROM ParticipationPlayer p " +
            "WHERE p.jugador.id = :jugadorId " +
            "AND p.leagueId = :leagueId " +
            "AND p.cancelada = false " +
            "AND p.golesMarcados > 0")
    int countPartidosConGol(@Param("jugadorId") Long jugadorId, @Param("leagueId") Long leagueId);

    // Cuenta partidos en los que el jugador dio al menos una asistencia (cancelada = false)
    @Query("SELECT COUNT(p) FROM ParticipationPlayer p " +
            "WHERE p.jugador.id = :jugadorId " +
            "AND p.leagueId = :leagueId " +
            "AND p.cancelada = false " +
            "AND p.asistencias > 0")
    int countPartidosConAsistencia(@Param("jugadorId") Long jugadorId, @Param("leagueId") Long leagueId);

    @Query("SELECT COUNT(DISTINCT p.encuentro.id) FROM ParticipationPlayer p " +
            "WHERE p.jugador.id = :jugadorId " +
            "AND p.leagueId = :leagueId " +
            "AND p.cancelada = false " +
            "AND (p.golesMarcados > 0 OR p.asistencias > 0)")
    int countPartidosConImpacto(@Param("jugadorId") Long jugadorId, @Param("leagueId") Long leagueId);

}
