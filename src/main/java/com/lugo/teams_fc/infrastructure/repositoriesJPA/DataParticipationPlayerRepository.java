package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DataParticipationPlayerRepository extends JpaRepository<ParticipationPlayer, Long> {

    List<ParticipationPlayer> findByJugadorId(Long jugadorId);

    List<ParticipationPlayer> findByEncuentroId(Long encuentroId);

    ParticipationPlayer findByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    long countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(Long encuentroId, Long equipoId);

    Optional<ParticipationPlayer> findByEncuentroIdAndJugador_UserName (Long encuentroId, String username);
}
