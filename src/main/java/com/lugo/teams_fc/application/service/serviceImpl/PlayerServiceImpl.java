package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.PersonalData;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PlayerServiceImpl implements PlayerService {
    private final PlayerRepository playerRepository;

    public PlayerServiceImpl(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public PlayerDTO save(PlayerDTO dto) {
        Player player = PlayerMapper.toEntity(dto);
        Player saved = playerRepository.save(player);
        return PlayerMapper.toDTO(saved);
    }

    public PlayerDTO update(Long id, PlayerDTO dto) {
        return playerRepository.findById(id)
                .map(existing -> {
                    Player updated = PlayerMapper.toEntity(dto);
                    updated.setId(id);
                    return PlayerMapper.toDTO(playerRepository.save(updated));
                })
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado con id: " + id));
    }

    @Override
    public void actualizarPerfil(String username, PersonalDataDTO nuevosDatos) {
        Player original = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado: " + username));

        // Actualiza datos personales básicos
        if (original.getPersonalData() == null) {
            original.setPersonalData(new PersonalData());
        }

        PersonalData data = original.getPersonalData();

        // ✅ Actualizamos solo los campos permitidos
        data.setDireccion(nuevosDatos.getDireccion());
        data.setTelefono(nuevosDatos.getTelefono());
        data.setBarrioResidencia(nuevosDatos.getBarrioResidencia());
        data.setContactoEmergencia(nuevosDatos.getTelefonoEmergencia());
        data.setEdad(nuevosDatos.getEdad());
        data.setEps(nuevosDatos.getEps());

        playerRepository.save(original);
    }






    public List<PlayerDTO> findAll() {
        return playerRepository.findAll().stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Optional<PlayerDTO> findById(Long id) {
        return playerRepository.findById(id).map(PlayerMapper::toDTO);
    }

    public void delete(Long id) {
        playerRepository.deleteById(id);
    }

    public Optional<Player> findByUsernameIgnoreCase(String username) {
        return playerRepository.findByUserNameIgnoreCase(username);
    }

    public boolean existsByUsername(String username) {
        return playerRepository.findByUserNameIgnoreCase(username).isPresent();
    }

    public List<PlayerDTO> searchByUsernameOrName(String query) {
        return playerRepository
                .findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(query, query, query)
                .stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }


    @Override
    public PlayerDTO findByUsername(String username) {
        return playerRepository
                .findByUserNameIgnoreCase(username)
                .map(PlayerMapper::toDTO)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Usuario no encontrado: " + username)
                );
    }
}
