package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Player;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository {
    Player save(Player player);
    Optional<Player> findById(Long id);
    List<Player> findAll();
    void deleteById(Long id);
    Optional<Player> findByUserName(String userName);
    boolean existsByUserName(String userName);
    List<Player> findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCase(String userName, String name);

}
