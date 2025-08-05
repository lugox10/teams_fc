package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;

import java.util.List;
import java.util.Optional;

public interface PlayerService {
    PlayerDTO save(PlayerDTO dto);
    PlayerDTO update(Long id, PlayerDTO dto);
    List<PlayerDTO> findAll();
    Optional<PlayerDTO> findById(Long id);
    void delete(Long id);
    Optional<com.lugo.teams_fc.domain.model.Player> findByUsernameIgnoreCase(String username);
    boolean existsByUsername(String username);
    List<PlayerDTO> searchByUsernameOrName(String query);

    PlayerDTO findByUsername (String username);

    List<PlayerRankingDTO> obtenerRankingGeneral ();
}
