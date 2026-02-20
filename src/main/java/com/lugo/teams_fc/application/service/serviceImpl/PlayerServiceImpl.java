package com.lugo.teams_fc.application.service.serviceImpl;


import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerEditProfileDTO;
import com.lugo.teams_fc.application.dto.PlayerRankingDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.mapper.PlayerRankingMapper;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.*;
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



// ... imports existentes ...


        // ... campos y constructor existentes ...

        // ================================================
        // ✅ MÉTODOS NUEVOS QUE FALTAN IMPLEMENTAR
        // ================================================

        @Override
        public Optional<PlayerDTO> findByEmailIgnoreCase(String email) {
            return playerRepository.findByPersonalData_EmailIgnoreCase(email)
                    .map(PlayerMapper::toDTO);
        }

        @Override
        public boolean existsByEmail(String email) {
            return playerRepository.findByPersonalData_EmailIgnoreCase(email).isPresent();
        }

        // ================================================
        // ✅ MÉTODO PARA VALIDAR CAMPOS ÚNICOS (RECOMENDADO)
        // ================================================

        private void validateUniqueFieldsForCreate(PlayerDTO dto) {
            // Validar username único
            if (existsByUsername(dto.getUserName())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El nombre de usuario '" + dto.getUserName() + "' ya está registrado"
                );
            }

            // Validar email único
            if (existsByEmail(dto.getPersonalData().getEmail())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El email '" + dto.getPersonalData().getEmail() + "' ya está registrado"
                );
            }
        }

        private void validateUniqueFieldsForUpdate(Long id, PlayerDTO dto) {
            // Buscar el jugador existente
            Player existingPlayer = playerRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

            // Validar username único (si cambió)
            if (!existingPlayer.getUserName().equalsIgnoreCase(dto.getUserName())) {
                if (existsByUsername(dto.getUserName())) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "El nombre de usuario '" + dto.getUserName() + "' ya está registrado"
                    );
                }
            }

            // Validar email único (si cambió)
            if (!existingPlayer.getPersonalData().getEmail().equalsIgnoreCase(dto.getPersonalData().getEmail())) {
                if (existsByEmail(dto.getPersonalData().getEmail())) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "El email '" + dto.getPersonalData().getEmail() + "' ya está registrado"
                    );
                }
            }
        }

        // ================================================
        // ✅ ACTUALIZAR MÉTODO save() CON VALIDACIONES
        // ================================================

        @Override
        public PlayerDTO save(PlayerDTO dto) {
            // Validar campos únicos antes de guardar
            validateUniqueFieldsForCreate(dto);

            PersonalDataDTO personal = dto.getPersonalData();
            if (personal == null || !personal.isTermsAccepted()) {
                throw new IllegalStateException("Términos no aceptados");
            }

            if (personal.getTermsAcceptedAt() == null) {
                personal.setTermsAcceptedAt(LocalDateTime.now());
            }

            personal.setPassword(passwordEncoder.encode(personal.getPassword()));

            Player player = PlayerMapper.toEntity(dto);
            Player saved = playerRepository.save(player);

            return PlayerMapper.toDTO(saved);
        }

        // ================================================
        // ✅ ACTUALIZAR MÉTODO update() CON VALIDACIONES
        // ================================================

        @Override
        public PlayerDTO update(Long id, PlayerDTO dto) {
            // Validar campos únicos antes de actualizar
            validateUniqueFieldsForUpdate(id, dto);

            return playerRepository.findById(id)
                    .map(existing -> {
                        // Mantener el ID existente
                        Player updated = PlayerMapper.toEntity(dto);
                        updated.setId(id);

                        // Mantener la contraseña si no se proporciona una nueva
                        if (dto.getPersonalData().getPassword() == null ||
                                dto.getPersonalData().getPassword().isBlank()) {
                            updated.getPersonalData().setPassword(
                                    existing.getPersonalData().getPassword()
                            );
                        } else {
                            // Codificar nueva contraseña
                            updated.getPersonalData().setPassword(
                                    passwordEncoder.encode(dto.getPersonalData().getPassword())
                            );
                        }

                        // Mantener la foto si no se proporciona una nueva
                        if (dto.getPhoto() == null || dto.getPhoto().isBlank()) {
                            updated.setPhoto(existing.getPhoto());
                        }

                        return PlayerMapper.toDTO(playerRepository.save(updated));
                    })
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Jugador no encontrado con id: " + id
                    ));
        }

        // ... resto de métodos existentes ...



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

    @Transactional
    public void actualizarPerfilCompleto(String username, PlayerEditProfileDTO dto, MultipartFile nuevaFoto) {
        Player player = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        // Actualizar campos básicos
        player.setName(dto.getName());
        player.setLastName(dto.getLastName());

        // Actualizar datos personales
        PersonalData data = player.getPersonalData();
        if (data == null) {
            data = new PersonalData();
            player.setPersonalData(data);
        }
        data.setDireccion(dto.getDireccion());
        data.setTelefono(dto.getTelefono());
        data.setBarrioResidencia(dto.getBarrioResidencia());
        data.setTelefonoEmergencia(dto.getTelefonoEmergencia());
        data.setEdad(dto.getEdad());
        data.setEps(dto.getEps());
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            data.setEmail(dto.getEmail());
        }

        // Contraseña
        if (dto.getNuevaPassword() != null && !dto.getNuevaPassword().isBlank()) {
            data.setPassword(passwordEncoder.encode(dto.getNuevaPassword()));
        }

        // Manejo de la foto
        if (nuevaFoto != null && !nuevaFoto.isEmpty()) {
            // Guardar nueva foto
            String rutaRelativa;
            try {
                rutaRelativa = fileStorageService.guardarArchivo(nuevaFoto, "players", username + "_foto");
            } catch (IOException e) {
                throw new RuntimeException("Error al guardar la nueva foto", e);
            }
            player.setPhoto("/uploads/" + rutaRelativa);
        } else {
            // Si no hay nueva foto, conservar la actual (que viene en el DTO)
            // Nota: dto.getPhoto() contiene la foto actual del formulario (campo hidden)
            player.setPhoto(dto.getPhoto());
        }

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
