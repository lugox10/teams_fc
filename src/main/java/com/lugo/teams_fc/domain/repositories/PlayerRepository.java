package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Player;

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

    long count();
}
