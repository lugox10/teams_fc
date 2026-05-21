package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.UserLeague;
import com.lugo.teams_fc.domain.model.UserLeagueId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DataUserLeagueRepository extends JpaRepository<UserLeague, UserLeagueId> {

    // Todas las ligas de un jugador
    List<UserLeague> findByPlayerId(Long playerId);

    // Todos los miembros de una liga
    List<UserLeague> findByLeagueId(Long leagueId);

    // Verificar si un jugador pertenece a una liga
    boolean existsByPlayerIdAndLeagueId(Long playerId, Long leagueId);

    // Obtener el registro específico (ya existe por id, pero podemos tener este método más explícito)
    Optional<UserLeague> findByPlayerIdAndLeagueId(Long playerId, Long leagueId);

    long countByLeagueId(Long leagueId);

    boolean existsByPlayerIdAndLeagueIdAndRole(Long playerId, Long leagueId, String role);

    long countByLeagueIdAndRole(Long leagueId, String role);

    @Query("SELECT ul FROM UserLeague ul JOIN FETCH ul.player WHERE ul.league.id = :leagueId")
    List<UserLeague> findByLeagueIdWithPlayer(@Param("leagueId") Long leagueId);

    @Query(value = "SELECT ul FROM UserLeague ul JOIN FETCH ul.player WHERE ul.league.id = :leagueId",
            countQuery = "SELECT COUNT(ul) FROM UserLeague ul WHERE ul.league.id = :leagueId")
    Page<UserLeague> findByLeagueIdWithPlayer(@Param("leagueId") Long leagueId, Pageable pageable);

    @Query("SELECT COUNT(ul) > 0 FROM UserLeague ul WHERE ul.league.id = :leagueId AND ul.player.personalData.email = :email AND ul.role = 'ADMIN'")
    boolean existsAdminByEmailAndLeagueId(@Param("leagueId") Long leagueId, @Param("email") String email);


    boolean existsByPlayerId(Long id);

    Optional<UserLeague> findFirstByPlayerIdAndRole(Long playerId, String role);
}