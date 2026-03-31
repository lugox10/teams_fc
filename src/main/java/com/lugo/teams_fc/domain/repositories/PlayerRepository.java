package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Player;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository {

    Player save(Player player);
    Optional<Player> findById(Long id);
    List<Player> findAll();
    void deleteById(Long id);
    Optional<Player> findByUserNameIgnoreCase(String username);
    boolean existsByUserNameIgnoreCase(String username);
    List<Player> findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String username,
            String name,
            String lastName
    );
    Optional<Player> findByPersonalData_EmailIgnoreCase(String email);

    long count();

    @Query("SELECT p FROM Player p WHERE p.personalData.email = :email")
    Optional<Player> findByPersonalDataEmail(@Param("email") String email);

    // Para recuperación por token
    @Query("SELECT p FROM Player p WHERE p.personalData.resetToken = :token")
    Optional<Player> findByPersonalDataResetToken(@Param("token") String token);


    List<Player> findAllById(Iterable<Long> ids);
    List<Player> findByLeagueId(Long leagueId);

    List<Player> searchByQueryAndLeagueId(String query, Long leagueId, Pageable pageable);
    List<Player> findPlayersByLeagueId(Long leagueId, Pageable pageable);


    List<Player> findAllByLeagueId(Long leagueId);


    Optional<Player> findByUserName(String userName);

    Page<Player> findByLeagueId(Long leagueId, Pageable pageable);

}
