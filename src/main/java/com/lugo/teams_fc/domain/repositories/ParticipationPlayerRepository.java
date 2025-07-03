package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;

import java.util.List;
import java.util.Optional;

public interface ParticipationPlayerRepository {
    ParticipationPlayer save(ParticipationPlayer participation);

    Optional<ParticipationPlayer> findById(Long id);

    List<ParticipationPlayer> findByJugadorId(Long jugadorId);

    List<ParticipationPlayer> findByEncuentroId(Long encuentroId);

    Optional<ParticipationPlayer> findByJugadorIdAndEncuentroId(Long jugadorId, Long encuentroId);

    long countByEncuentroIdAndEquipoIdAndAsistenciaConfirmadaTrue(Long encuentroId, Long equipoId);

}
