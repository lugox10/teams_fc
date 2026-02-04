// DataPlayerStatsRepository.java
package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DataPlayerStatsRepository extends JpaRepository<PlayerStats, Long> {
    Optional<PlayerStats> findByJugadorId(Long playerId);

    Optional<Player> findByJugador_UserName (String userName);

    Optional<PlayerStats> findByJugador (Player jugador);

    List<PlayerStats> findAll();
}
