package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DataPlayerRepository extends JpaRepository<Player, Long> {

    Optional<Player> findByUserNameIgnoreCase(String userName);

    boolean existsByUserNameIgnoreCase(String userName);

    List<Player> findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String userName,
            String name,
            String lastName
    );


    Optional<Player> findByPersonalData_EmailIgnoreCase(String email);

    Optional<Player> findByPersonalDataResetToken(String token);

    // NUEVO: filtrar por liga (jugadores que tienen esa liga como principal)
    List<Player> findByLeagueId(Long leagueId);//para borrar


    @Query("SELECT p FROM Player p WHERE EXISTS (SELECT ul FROM UserLeague ul WHERE ul.player.id = p.id AND ul.league.id = :leagueId) AND (LOWER(p.userName) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Player> searchByQueryAndLeagueId(@Param("query") String query, @Param("leagueId") Long leagueId, Pageable pageable);

    @Query("SELECT p FROM Player p WHERE EXISTS (SELECT ul FROM UserLeague ul WHERE ul.player.id = p.id AND ul.league.id = :leagueId)")
    List<Player> findPlayersByLeagueId(@Param("leagueId") Long leagueId, Pageable pageable);


    @Query("SELECT p FROM Player p JOIN UserLeague ul ON p.id = ul.player.id WHERE ul.league.id = :leagueId")
    List<Player> findAllByLeagueId(@Param("leagueId") Long leagueId);
    // Nuevo método paginado
    Page<Player> findByLeagueId(Long leagueId, Pageable pageable);

    @Query("SELECT p FROM Player p WHERE EXISTS (SELECT ul FROM UserLeague ul WHERE ul.player.id = p.id AND ul.league.id = :leagueId)")
    Page<Player> findPlayersByLeagueIdPaged(@Param("leagueId") Long leagueId, Pageable pageable);

}
