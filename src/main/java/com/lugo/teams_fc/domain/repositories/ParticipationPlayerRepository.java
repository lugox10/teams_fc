package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParticipationPlayerRepository {
    ParticipationPlayer save(ParticipationPlayer participation);

    Optional<ParticipationPlayer> findById(Long id);

    List<ParticipationPlayer> findByJugadorId(Long jugadorId);

    List<ParticipationPlayer> findByEncuentroId(Long encuentroId);

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    // NUEVOS: métodos explícitos que indican que queremos las relaciones (fetch)
    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(Long jugadorId, Long encuentroId);

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalseFetch(Long jugadorId, Long encuentroId);

    long countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(Long encuentroId, Long equipoId);

    @Query ("SELECT p FROM ParticipationPlayer p WHERE p.encuentro.id = :encuentroId AND p.jugador.userName = :userName")
    Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserName (@Param ("encuentroId") Long id, @Param("userName") String userName);

    List<ParticipationPlayer> findTop5ByJugador_IdOrderByEncuentro_FechaDesc(Long jugadorId);

    @Query("SELECT COUNT(DISTINCT p.encuentro.id) FROM ParticipationPlayer p")
    long countTotalEncuentrosConParticipaciones();



    List<ParticipationPlayer> findAll();

    void delete(ParticipationPlayer participacion);

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalse(Long jugadorId, Long encuentroId);

    List<ParticipationPlayer> findByJugadorIdAndCanceladaFalse(Long id);

    List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalse(Long encuentroId);

    Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserNameIgnoreCase(Long encuentroId, String userName);

    Optional<ParticipationPlayer> findTopByJugadorIdOrderByEncuentro_FechaDesc(Long id);

    List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(Long matchId);

    List<ParticipationPlayer> findDeudasPendientesByUsername(String username);
    List<ParticipationPlayer> findByLeagueId(Long leagueId);

    long countDistinctEncuentrosByLeagueId(Long leagueId);
    List<ParticipationPlayer> findByJugadorIdAndLeagueIdAndCanceladaFalse(Long jugadorId, Long leagueId);
    List<ParticipationPlayer> findTop5ByJugadorIdAndLeagueIdOrderByEncuentroFechaDesc(Long jugadorId, Long leagueId);

    Object countByEncuentroIdAndAsistenciaConfirmadaTrue(Long id);

    List<ParticipationPlayer> findDeudasPendientesByLeague(Long leagueId);

    int countDeudasPendientesByJugador(Long jugadorId);

    List<ParticipationPlayer> findAllByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    int countPartidosConGol(Long jugadorId, Long leagueId);
    int countPartidosConAsistencia(Long jugadorId, Long leagueId);
    int countPartidosConImpacto(Long jugadorId, Long leagueId);

}
