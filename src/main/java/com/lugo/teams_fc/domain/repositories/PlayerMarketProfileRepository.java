package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.PlayerMarketProfile;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlayerMarketProfileRepository extends JpaRepository<PlayerMarketProfile, Long> {

    Optional<PlayerMarketProfile> findByPlayerId(Long playerId);

    @Query("""
    SELECT p
    FROM PlayerMarketProfile p
    WHERE p.active = true
      AND p.visible = true
      AND (:query IS NULL OR :query = '' OR
            LOWER(COALESCE(p.player.userName, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.player.name, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.player.lastName, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(CONCAT(COALESCE(p.player.name, ''), ' ', COALESCE(p.player.lastName, ''))) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.city, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.department, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.country, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', :query, '%')))
      AND (:city IS NULL OR :city = '' OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%')))
      AND (:department IS NULL OR :department = '' OR LOWER(p.department) LIKE LOWER(CONCAT('%', :department, '%')))
      AND (:country IS NULL OR :country = '' OR LOWER(p.country) LIKE LOWER(CONCAT('%', :country, '%')))
      AND (:position IS NULL OR p.player.playingPosition = :position)
      AND (:weekendsAvailable IS NULL OR p.weekendsAvailable = :weekendsAvailable)
      AND (:weekdaysAvailable IS NULL OR p.weekdaysAvailable = :weekdaysAvailable)
      AND (:acceptsFriendlyMatches IS NULL OR p.acceptsFriendlyMatches = :acceptsFriendlyMatches)
      AND (:acceptsTournamentMatches IS NULL OR p.acceptsTournamentMatches = :acceptsTournamentMatches)
    ORDER BY COALESCE(p.marketScore, 0) DESC, p.updatedAt DESC
""")
    List<PlayerMarketProfile> findAvailableProfiles(
            @Param("query") String query,
            @Param("city") String city,
            @Param("department") String department,
            @Param("country") String country,
            @Param("position") PlayingPosition position,
            @Param("weekendsAvailable") Boolean weekendsAvailable,
            @Param("weekdaysAvailable") Boolean weekdaysAvailable,
            @Param("acceptsFriendlyMatches") Boolean acceptsFriendlyMatches,
            @Param("acceptsTournamentMatches") Boolean acceptsTournamentMatches
    );
}