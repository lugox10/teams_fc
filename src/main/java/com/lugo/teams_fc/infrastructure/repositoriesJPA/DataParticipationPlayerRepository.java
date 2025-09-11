package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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
            SUM(pp.asistencias),
            SUM(pp.golesMarcados),
            COUNT(pp)
        )
        FROM ParticipationPlayer pp
        JOIN pp.jugador j
        GROUP BY j.userName
        ORDER BY SUM(pp.golesMarcados) DESC
    """)
    List<PlayerRankingDTO> findRankingDTO();

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroIdAndCanceladaFalse(Long jugadorId, Long encuentroId);

    List<ParticipationPlayer> findByEncuentroIdAndCanceladaFalse(Long encuentroId);

    List<ParticipationPlayer> findAllByCanceladaFalse();


    List<ParticipationPlayer> findByJugadorIdAndCanceladaFalse(Long id);


}
