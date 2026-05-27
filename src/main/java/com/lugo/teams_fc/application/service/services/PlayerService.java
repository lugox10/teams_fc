package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerEditProfileDTO;
import com.lugo.teams_fc.application.dto.PlayerRegistroDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.RegistroYCrearAdminLigaDTO;
import com.lugo.teams_fc.domain.model.Player;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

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


    String guardarFotoJugador(String username, MultipartFile archivo) throws IOException;

    PlayerDTO findByUsername(String username);


    Optional<PlayerDTO> findByEmailIgnoreCase(String email);


    boolean existsByEmail(String email);

    List<PlayerDTO> searchByUsernameOrNameOrLastName(String query, Long leagueId);

    PlayerDTO registrarAdminConLiga(RegistroYCrearAdminLigaDTO dto) throws IOException;

    void asociarJugadorALiga(Long playerId, Long ligaId);


    List<PlayerDTO> findTop20ByLeagueId(Long leagueId);

    List<PlayerDTO> findByLeagueId(Long leagueId);

    List<Player> findPlayersByLeagueId(Long leagueId);

    Page<PlayerDTO> findPageByLeagueId(Long leagueId, Pageable pageable);

    // En PlayerService.java
    default void registrarJugador(PlayerRegistroDTO dto, Long ligaId) {

    }

}
