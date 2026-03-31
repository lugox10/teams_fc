package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.League;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DataLeagueRepository extends JpaRepository<League, Long> {
    // Buscar por nombre (útil para validar unicidad)
    Optional<League> findByName(String name);

    boolean existsByName(String name);

    List<League> findByNameContainingIgnoreCase(String name);
    @Query("SELECT l FROM League l LEFT JOIN FETCH l.createdBy WHERE l.id = :id")
    Optional<League> findByIdWithDetails(@Param("id") Long id);


}