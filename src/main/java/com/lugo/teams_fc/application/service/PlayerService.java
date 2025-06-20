package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.domain.repository.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public PlayerDTO save(PlayerDTO dto) {
        var entity = PlayerMapper.toEntity(dto);
        var saved = playerRepository.save(entity);
        return PlayerMapper.toDTO(saved);
    }

    public Optional<PlayerDTO> findById(Long id) {
        return playerRepository.findById(id)
                .map(PlayerMapper::toDTO);
    }

    public List<PlayerDTO> findAll() {
        return playerRepository.findAll().stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    public void delete(Long id) {
        playerRepository.deleteById(id);
    }

    public Optional<PlayerDTO> findByUsername(String username) {
        return playerRepository.findByUserName(username)
                .map(PlayerMapper::toDTO);
    }

}
