package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public PlayerDTO save(PlayerDTO dto) {
        Player player = PlayerMapper.toEntity(dto);
        Player saved = playerRepository.save(player);
        return PlayerMapper.toDTO(saved);
    }

    public PlayerDTO update(Long id, PlayerDTO dto) {
        Optional<Player> optionalPlayer = playerRepository.findById(id);
        if (optionalPlayer.isPresent()) {
            Player player = PlayerMapper.toEntity(dto);
            player.setId(id);
            Player updated = playerRepository.save(player);
            return PlayerMapper.toDTO(updated);
        }
        throw new RuntimeException("Jugador no encontrado con id: " + id);
    }

    public List<PlayerDTO> findAll() {
        List<PlayerDTO> result = new ArrayList<>();
        List<Player> players = playerRepository.findAll();
        for (Player player : players) {
            result.add(PlayerMapper.toDTO(player));
        }
        return result;
    }

    public Optional<PlayerDTO> findById(Long id) {
        Optional<Player> playerOpt = playerRepository.findById(id);
        return playerOpt.map(PlayerMapper::toDTO);
    }

    public void delete(Long id) {
        playerRepository.deleteById(id);
    }

    public Optional<PlayerDTO> findByUsername(String username) {
        Optional<Player> player = playerRepository.findByUserName(username);
        return player.map(PlayerMapper::toDTO);
    }

    public List<PlayerDTO> searchByUsernameOrName(String query) {
        List<Player> resultados = playerRepository
                .findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query, query);

        List<PlayerDTO> jugadores = new ArrayList<>();
        for (Player jugador : resultados) {
            jugadores.add(PlayerMapper.toDTO(jugador));
        }
        return jugadores;
    }
}
