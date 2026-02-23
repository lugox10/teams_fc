package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.model.PlayerStatsId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DataPlayerStatsRepository extends JpaRepository<PlayerStats, PlayerStatsId> {

    // Buscar por ID del jugador (parte de la clave compuesta)
    @Query("SELECT ps FROM PlayerStats ps WHERE ps.id.playerId = :playerId")
    Optional<PlayerStats> findByJugadorId(@Param("playerId") Long playerId);

    // Buscar por username del jugador (puede ser útil)
    @Query("SELECT p FROM Player p WHERE p.userName = :userName")
    Optional<Player> findByJugador_UserName(@Param("userName") String userName);

    // Buscar por objeto jugador (derivado)
    Optional<PlayerStats> findByJugador(Player jugador);

    // Buscar todas las estadísticas de una liga
    List<PlayerStats> findByLeagueId(Long leagueId);
}