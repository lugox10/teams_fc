package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerEditProfileDTO;
import com.lugo.teams_fc.domain.model.Player;
import org.springframework.web.multipart.MultipartFile;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface PlayerService {
    PlayerDTO save(PlayerDTO dto);
    PlayerDTO update(Long id, PlayerDTO dto);
    List<PlayerDTO> findAll();
    Optional<PlayerDTO> findById(Long id);
    void delete(Long id);

    Optional<Player> findByUsernameIgnoreCase(String username);
    boolean existsByUsername(String username);

    List<PlayerDTO> searchByUsernameOrNameOrLastName(String query);


    void actualizarPerfilCompleto(String username, PlayerEditProfileDTO dto, MultipartFile nuevaFoto);

    // ✅ Este es el que te faltaba definir bien
    String guardarFotoJugador(String username, MultipartFile archivo) throws IOException;

    PlayerDTO findByUsername(String username);

    // ✅ Agregar este método para buscar por email
    Optional<PlayerDTO> findByEmailIgnoreCase(String email);

    // ✅ También podrías agregar para validaciones
    boolean existsByEmail(String email);



}
