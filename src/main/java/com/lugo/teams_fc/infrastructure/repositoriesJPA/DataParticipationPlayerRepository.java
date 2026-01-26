package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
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

    @Query("""
    SELECT new com.lugo.teams_fc.application.dto.PlayerRankingDTO(
        j.userName,
        COALESCE(SUM(pp.asistencias), 0),
        COALESCE(SUM(pp.golesMarcados), 0),
        COALESCE(COUNT(pp), 0),
        e.posicionMasFrecuente,
        COALESCE((SUM(pp.golesMarcados) * 4 + SUM(pp.asistencias) * 3), 0)
    )
    FROM ParticipationPlayer pp
    JOIN pp.jugador j
    LEFT JOIN PlayerStats e WITH e.jugador = j
    GROUP BY j.id, j.userName, e.posicionMasFrecuente
    ORDER BY (COALESCE(SUM(pp.golesMarcados),0) * 4 + COALESCE(SUM(pp.asistencias),0) * 3) DESC
""")
    List<PlayerRankingDTO> findRankingDTO();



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

}
