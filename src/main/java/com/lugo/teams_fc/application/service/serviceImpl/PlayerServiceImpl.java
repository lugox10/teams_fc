package com.lugo.teams_fc.application.service.serviceImpl;


import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerEditProfileDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.mapper.PlayerRankingMapper;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.PersonalData;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PlayerServiceImpl implements PlayerService {
    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final ParticipationPlayerRepository participationPlayerRepository; // ¡Ojo con esto!

    public PlayerServiceImpl(PlayerRepository playerRepository,
                             PasswordEncoder passwordEncoder,
                             FileStorageService fileStorageService,
                             ParticipationPlayerRepository participationPlayerRepository) {
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
        this.participationPlayerRepository = participationPlayerRepository;
    }



    public PlayerDTO save(PlayerDTO dto) {

        PersonalDataDTO personal = dto.getPersonalData();

        if (personal == null || !personal.isTermsAccepted()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes aceptar los Términos y la Política de Privacidad"
            );
        }

        // 👇 solo si aún no tiene fecha
        if (personal.getTermsAcceptedAt() == null) {
            personal.setTermsAcceptedAt(LocalDateTime.now());
        }

        // 👇 codificamos solo una vez
        personal.setPassword(passwordEncoder.encode(personal.getPassword()));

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


// ya lo tenías bien

    @Override
    public String guardarFotoJugador(String username, MultipartFile archivo) throws IOException {
        Player jugador = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        // Usamos FileStorageService para guardar la imagen
        String rutaRelativa = fileStorageService.guardarArchivo(archivo, "players", username + "_foto");

        jugador.setPhoto("/uploads/" + rutaRelativa);
        playerRepository.save(jugador);

        return rutaRelativa;
    }


    public PlayerEditProfileDTO mapearAEditProfile(PlayerDTO player) {
        PersonalDataDTO personal = player.getPersonalData();
        if (personal == null) personal = new PersonalDataDTO();

        return new PlayerEditProfileDTO(
                player.getName(),
                player.getLastName(),
                player.getPhoto(),
                player.getPlayingPosition(),
                personal.getDireccion(),
                personal.getTelefono(),
                personal.getEmail(),
                "", // nuevaPassword (se deja vacío)
                personal.getBarrioResidencia(),
                personal.getTelefonoEmergencia(),
                personal.getEdad(),
                personal.getEps()
        );
    }

    @Override
    public void actualizarPerfilCompleto(String username, PlayerEditProfileDTO dto, MultipartFile nuevaFoto) {
        // 1) Obtengo el jugador
        Player player = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        // 2) Actualizo datos básicos
        player.setName(dto.getName());
        player.setLastName(dto.getLastName());
        // player.setPlayingPosition(dto.getPlayingPosition()); // si lo necesitas

        // 3) Aseguro personalData
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalData());
        }
        PersonalData data = player.getPersonalData();
        data.setDireccion(dto.getDireccion());
        data.setTelefono(dto.getTelefono());
        data.setBarrioResidencia(dto.getBarrioResidencia());
        data.setTelefonoEmergencia(dto.getTelefonoEmergencia());
        data.setEdad(dto.getEdad());
        data.setEps(dto.getEps());
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            data.setEmail(dto.getEmail());
        }

        // 4) Solo si vino contraseña nueva y no está vacía, la codifico
        if (dto.getNuevaPassword() != null && !dto.getNuevaPassword().isBlank()) {
            data.setPassword(passwordEncoder.encode(dto.getNuevaPassword()));
        }

        // 5) Si suben foto, delego a guardarFotoJugador (ya guarda en disco y BD)
        if (nuevaFoto != null && !nuevaFoto.isEmpty()) {
            try {
                guardarFotoJugador(username, nuevaFoto);
            } catch (IOException e) {
                throw new RuntimeException("Error al guardar la nueva foto", e);
            }
        }
        // 6) Guardo todos los cambios restantes
        playerRepository.save(player);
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



    @Override
    public List<PlayerDTO> searchByUsernameOrNameOrLastName(String query) {
        if (query == null || query.isBlank()) {
            return List.of(); // evita NPE por query nulo o vacío
        }

        List<Player> players;
        try {
            players = playerRepository.findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                    query, query, query
            );
        } catch (Exception e) {
            // loguealo si querés
            return List.of();
        }

        if (players == null || players.isEmpty()) return List.of();

        return players.stream()
                .map(PlayerMapper::toDTO) // o playerMapper::toDTO si usás instancia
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
