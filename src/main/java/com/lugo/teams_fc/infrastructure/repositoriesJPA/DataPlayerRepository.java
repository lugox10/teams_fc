package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerStats;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
