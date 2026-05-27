package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PersonalDataDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerEditProfileDTO;
import com.lugo.teams_fc.application.dto.PlayerRegistroDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.RegistroYCrearAdminLigaDTO; // Ajusta el package según tu estructura
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.application.service.services.PlayerService;
import com.lugo.teams_fc.application.service.services.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final ParticipationPlayerRepository participationPlayerRepository;
    private final ActiveLeagueService activeLeagueService;
    private final UserLeagueRepository userLeagueRepository;

    private final LeagueRepository leagueRepository;
    private final PlayerStatsRepository playerStatsRepository;
    private final SubscriptionService subscriptionService;
    private final LeagueService leagueService;


    private void validateUniqueFieldsForCreate(PlayerDTO dto) {
        if (existsByUsername(dto.getUserName())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de usuario '" + dto.getUserName() + "' ya está registrado"
            );
        }
        if (existsByEmail(dto.getPersonalData().getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El email '" + dto.getPersonalData().getEmail() + "' ya está registrado"
            );
        }
    }

    private void validateUniqueFieldsForUpdate(Long id, PlayerDTO dto) {
        Player existingPlayer = playerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        if (!existingPlayer.getUserName().equalsIgnoreCase(dto.getUserName())) {
            if (existsByUsername(dto.getUserName())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El nombre de usuario '" + dto.getUserName() + "' ya está registrado"
                );
            }
        }

        if (!existingPlayer.getPersonalData().getEmail().equalsIgnoreCase(dto.getPersonalData().getEmail())) {
            if (existsByEmail(dto.getPersonalData().getEmail())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El email '" + dto.getPersonalData().getEmail() + "' ya está registrado"
                );
            }
        }
    }

    private void verificarPermisoParaModificar(Long targetPlayerId) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        Player targetPlayer = playerRepository.findById(targetPlayerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        if (currentPlayer.getId().equals(targetPlayerId)) {
            return;
        }

        boolean esAdmin = userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(
                currentPlayer.getId(),
                targetPlayer.getLeagueId(),
                "ADMIN"
        );
        if (!esAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar este jugador.");
        }
    }


    @Override
    @Transactional
    public PlayerDTO save(PlayerDTO dto) {
        validateUniqueFieldsForCreate(dto);

        PersonalDataDTO personal = dto.getPersonalData();
        if (personal == null || !personal.isTermsAccepted()) {
            throw new IllegalStateException("Términos no aceptados");
        }
        if (personal.getTermsAcceptedAt() == null) {
            personal.setTermsAcceptedAt(LocalDateTime.now());
        }
        personal.setPassword(passwordEncoder.encode(personal.getPassword()));

        // Para un jugador normal, leagueId es null
        Player player = PlayerMapper.toEntity(dto, null); // ← CAMBIO AQUÍ

        Player saved = playerRepository.save(player);
        return PlayerMapper.toDTO(saved);
    }

    @Override
    @Transactional
    public PlayerDTO update(Long id, PlayerDTO dto) {
        verificarPermisoParaModificar(id);
        validateUniqueFieldsForUpdate(id, dto);

        return playerRepository.findById(id)
                .map(existing -> {

                    Player updated = PlayerMapper.toEntity(dto, existing.getLeagueId());
                    updated.setId(id);

                    // Mantener contraseña si no se proporciona nueva
                    if (dto.getPersonalData().getPassword() == null ||
                            dto.getPersonalData().getPassword().isBlank()) {
                        updated.getPersonalData().setPassword(
                                existing.getPersonalData().getPassword()
                        );
                    } else {
                        updated.getPersonalData().setPassword(
                                passwordEncoder.encode(dto.getPersonalData().getPassword())
                        );
                    }

                    // Mantener foto si no se proporciona nueva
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

    @Override
    @Transactional(readOnly = true)
    public List<PlayerDTO> findAll() {
        return playerRepository.findAll().stream()
                .map(PlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlayerDTO> findById(Long id) {
        return playerRepository.findById(id).map(PlayerMapper::toDTO);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        verificarPermisoParaModificar(id);
        playerRepository.deleteById(id);
    }

    // ======================== BÚSQUEDAS ========================

    @Override
    @Transactional(readOnly = true)
    public Optional<Player> findByUsernameIgnoreCase(String username) {
        return playerRepository.findByUserNameIgnoreCase(username);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return playerRepository.findByUserNameIgnoreCase(username).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerDTO> searchByUsernameOrNameOrLastName(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        try {
            List<Player> players = playerRepository.findByUserNameContainingIgnoreCaseOrNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                    query, query, query
            );
            return players.stream()
                    .map(PlayerMapper::toDTO)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PlayerDTO findByUsername(String username) {
        return playerRepository
                .findByUserNameIgnoreCase(username)
                .map(PlayerMapper::toDTO)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Usuario no encontrado: " + username)
                );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlayerDTO> findByEmailIgnoreCase(String email) {
        return playerRepository.findByPersonalData_EmailIgnoreCase(email)
                .map(PlayerMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return playerRepository.findByPersonalData_EmailIgnoreCase(email).isPresent();
    }


    @Override
    @Transactional
    public PlayerDTO registrarAdminConLiga(RegistroYCrearAdminLigaDTO dto) throws IOException {
        // Validar unicidad de username y email
        if (existsByUsername(dto.getUserName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nombre de usuario '" + dto.getUserName() + "' ya está registrado");
        }
        if (existsByEmail(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El email '" + dto.getEmail() + "' ya está registrado");
        }

        // Crear PersonalData
        PersonalData personalData = PersonalData.builder()
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .telefono(dto.getTelefono())
                .termsAccepted(true)
                .termsAcceptedAt(LocalDateTime.now())
                .build();

        // Crear Player (admin) sin foto
        Player admin = Player.builder()
                .userName(dto.getUserName())
                .name(dto.getName())
                .lastName(dto.getLastName())
                .playingPosition(null)
                .personalData(personalData)
                .registrationDate(LocalDateTime.now())
                .role(RoleType.ADMIN)
                .photo(null)
                .build();
        admin = playerRepository.save(admin);

        // Crear la liga (sin campos de plan, solo datos básicos)
        League league = League.builder()
                .name(dto.getNombreLiga())
                .createdAt(LocalDateTime.now())
                .createdBy(admin)
                .maxPlayers(dto.getMaxPlayers() != null ? dto.getMaxPlayers() : 40) // valor temporal
                .visibility(LeagueVisibility.PUBLIC)
                .build();
        league = leagueRepository.save(league);

        // Crear suscripción inicial (FREE) - esto ya asignará los límites correctos
        subscriptionService.createInitialSubscription(league.getId());

        // Guardar logo si existe
        if (dto.getLogoLiga() != null && !dto.getLogoLiga().isEmpty()) {
            try {
                String logoPath = fileStorageService.guardarArchivo(
                        dto.getLogoLiga(),
                        league.getId(),
                        "leagues",
                        "logo_league_" + league.getId()
                );
                league.setLogoPath("/uploads/" + logoPath);
                league = leagueRepository.save(league);
            } catch (IOException e) {
                throw new RuntimeException("Error al guardar el logo de la liga", e);
            }
        }

        // Asignar leagueId al admin
        admin.setLeagueId(league.getId());
        admin = playerRepository.save(admin);

        // Crear UserLeague como ADMIN
        UserLeague userLeague = UserLeague.builder()
                .id(new UserLeagueId(admin.getId(), league.getId()))
                .player(admin)
                .league(league)
                .role("ADMIN")
                .joinedAt(LocalDateTime.now())
                .build();
        userLeagueRepository.save(userLeague);

        // Crear PlayerStats iniciales
        PlayerStats stats = PlayerStats.builder()
                .id(new PlayerStatsId(admin.getId(), league.getId()))
                .jugador(admin)
                .league(league)
                .cancelaciones(0)
                .build();
        playerStatsRepository.save(stats);

        log.info("Admin y liga creados: {} - {}", admin.getUserName(), league.getName());

        return PlayerMapper.toDTO(admin);
    }

    @Override
    @Transactional
    public void asociarJugadorALiga(Long playerId, Long ligaId) {
        // 1. Verificar límite de jugadores según el plan
        if (!leagueService.canAddPlayer(ligaId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La liga ha alcanzado el límite de jugadores permitido por el plan.");
        }

        // 2. Buscar jugador y liga
        Player jugador = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));
        League liga = leagueRepository.findById(ligaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        // 3. Crear UserLeague
        UserLeague userLeague = UserLeague.builder()
                .id(new UserLeagueId(jugador.getId(), liga.getId()))
                .player(jugador)
                .league(liga)
                .role("MEMBER")
                .joinedAt(LocalDateTime.now())
                .build();
        userLeagueRepository.save(userLeague);

        // 4. Crear estadísticas iniciales
        PlayerStats stats = PlayerStats.builder()
                .id(new PlayerStatsId(jugador.getId(), liga.getId()))
                .jugador(jugador)
                .league(liga)
                .cancelaciones(0)
                .totalGoles(0)
                .totalAsistencias(0)
                .totalParticipaciones(0)
                .partidosGanados(0)
                .partidosEmpatados(0)
                .vecesComoArquero(0)
                .build();
        playerStatsRepository.save(stats);

        log.info("Jugador {} asociado a liga {} con estadísticas iniciales", jugador.getUserName(), liga.getName());
    }

    @Override
    public List<PlayerDTO> searchByUsernameOrNameOrLastName(String query, Long leagueId) {
        if (query == null || query.isBlank() || leagueId == null) return List.of();
        Pageable topTwenty = PageRequest.of(0, 20);
        List<Player> players = playerRepository.searchByQueryAndLeagueId(query, leagueId, topTwenty);
        return players.stream().map(PlayerMapper::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<PlayerDTO> findTop20ByLeagueId(Long leagueId) {
        if (leagueId == null) return List.of();
        Pageable topTwenty = PageRequest.of(0, 20);
        List<Player> players = playerRepository.findPlayersByLeagueId(leagueId, topTwenty);
        return players.stream().map(PlayerMapper::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<PlayerDTO> findByLeagueId(Long leagueId) {
        if (leagueId == null) {
            return Collections.emptyList();
        }
        // Usa el repositorio con JOIN a user_leagues
        List<Player> players = playerRepository.findAllByLeagueId(leagueId);
        return players.stream()
                .map(PlayerMapper::toDTO)  // Llamada estática, no inyectada
                .collect(Collectors.toList());
    }

    @Override
    public List<Player> findPlayersByLeagueId(Long leagueId) {
        return playerRepository.findByLeagueId(leagueId);
    }

    @Override
    public Page<PlayerDTO> findPageByLeagueId(Long leagueId, Pageable pageable) {
        Page<Player> page = playerRepository.findByLeagueId(leagueId, pageable);
        return page.map(PlayerMapper::toDTO);
    }

    @Override
    @Transactional
    public void registrarJugador(PlayerRegistroDTO dto, Long ligaId) {
        // Validar unicidad de username y email
        if (existsByUsername(dto.getUserName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre de usuario o apodo ya está registrado");
        }
        if (existsByEmail(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El email ya está registrado");
        }

        // Crear PersonalData con solo los campos necesarios (los demás quedarán null)
        PersonalData personalData = PersonalData.builder()
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .termsAccepted(dto.isTermsAccepted())
                .termsAcceptedAt(LocalDateTime.now())
                .edad(dto.getEdad())
                // direccion, telefono, barrioResidencia, telefonoEmergencia, eps quedan null
                .build();

        Player player = Player.builder()
                .userName(dto.getUserName())
                .name(dto.getName())
                .lastName(dto.getLastName())
                .playingPosition(dto.getPlayingPosition())
                .personalData(personalData)
                .registrationDate(LocalDateTime.now())
                .role(RoleType.USER)
                .leagueId(ligaId)  // puede ser null si no viene de invitación
                .build();

        // Guardar foto si se subió
        if (dto.getFoto() != null && !dto.getFoto().isEmpty()) {
            try {
                // Usar el método de 3 parámetros que funcionaba
                String rutaRelativa = fileStorageService.guardarArchivo(
                        dto.getFoto(), "players", dto.getUserName() + "_foto");
                player.setPhoto("/uploads/" + rutaRelativa);
            } catch (IOException e) {
                throw new RuntimeException("Error al guardar la foto", e);
            }
        }

        Player saved = playerRepository.save(player);

        // Si viene con ligaId, asociar a la liga (ej. por invitación)
        if (ligaId != null) {
            asociarJugadorALiga(saved.getId(), ligaId);
        }

        log.info("Jugador registrado: {}", saved.getUserName());
    }


    @Override
    @Transactional
    public String guardarFotoJugador(String username, MultipartFile archivo) throws IOException {
        Player jugador = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!currentPlayer.getUserName().equalsIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes cambiar la foto de otro usuario.");
        }

        // Obtener el leagueId del jugador (debe estar asociado a una liga)
        Long leagueId = jugador.getLeagueId();
        if (leagueId == null) {
            // Fallback: usar la liga activa del usuario actual (puede ser la misma)
            leagueId = activeLeagueService.getCurrentLeagueId();
        }

        String rutaRelativa = fileStorageService.guardarArchivo(archivo, leagueId, "players", username + "_foto");
        String rutaCompleta = "/uploads/" + rutaRelativa;
        jugador.setPhoto(rutaCompleta);
        playerRepository.save(jugador);

        return rutaCompleta;
    }

    @Override
    @Transactional
    public void actualizarPerfilCompleto(String username, PlayerEditProfileDTO dto, MultipartFile nuevaFoto) {
        Player player = playerRepository.findByUserNameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!currentPlayer.getUserName().equalsIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes modificar el perfil de otro usuario.");
        }

        // Actualizar campos básicos
        player.setName(dto.getName());
        player.setLastName(dto.getLastName());
        if (dto.getPlayingPosition() != null) {
            player.setPlayingPosition(dto.getPlayingPosition());
        }

        // Datos personales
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

        // Email (si cambia, validar unicidad)
        if (dto.getEmail() != null && !dto.getEmail().isBlank() &&
                !dto.getEmail().equalsIgnoreCase(data.getEmail())) {
            if (existsByEmail(dto.getEmail())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El email '" + dto.getEmail() + "' ya está registrado");
            }
            data.setEmail(dto.getEmail());
        }

        // Contraseña (si se proporciona nueva)
        if (dto.getNuevaPassword() != null && !dto.getNuevaPassword().isBlank()) {
            data.setPassword(passwordEncoder.encode(dto.getNuevaPassword()));
        }

        // Manejo de la foto: igual que en guardarFotoJugador
        if (nuevaFoto != null && !nuevaFoto.isEmpty()) {
            try {
                Long leagueId = player.getLeagueId();
                if (leagueId == null) {
                    leagueId = activeLeagueService.getCurrentLeagueId();
                }
                String rutaRelativa = fileStorageService.guardarArchivo(
                        nuevaFoto,
                        leagueId,
                        "players",
                        username + "_foto"
                );
                String rutaCompleta = "/uploads/" + rutaRelativa;
                player.setPhoto(rutaCompleta);
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error al guardar la nueva foto", e);
            }
        } else {
            // Si no se sube nueva foto, mantener la ruta existente (que ya debería tener el prefijo)
            player.setPhoto(dto.getPhoto());
        }

        playerRepository.save(player);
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
                "",
                personal.getBarrioResidencia(),
                personal.getTelefonoEmergencia(),
                personal.getEdad(),
                personal.getEps()
        );
    }

}