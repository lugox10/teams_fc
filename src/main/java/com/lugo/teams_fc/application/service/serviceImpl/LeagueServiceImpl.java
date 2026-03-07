package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.leagueDTO.CreateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UpdateLeagueRequest;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.application.mapper.LeagueMapper;
import com.lugo.teams_fc.application.mapper.UserLeagueMapper;
import com.lugo.teams_fc.application.dto.leagueDTO.CrearAdminRequest;
import com.lugo.teams_fc.application.service.LeagueService;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeagueServiceImpl implements LeagueService {

    private final LeagueRepository leagueRepository;
    private final UserLeagueRepository userLeagueRepository;
    private final PlayerRepository playerRepository;
    private final ActiveLeagueService activeLeagueService;
    private final FileStorageService fileStorageService;
    private final LeagueMapper leagueMapper;
    private final UserLeagueMapper userLeagueMapper;
    private final SubscriptionService subscriptionService;
    private final PlanLimitsService planLimitsService;
    private final PasswordEncoder passwordEncoder;
    private final EmailServiceImpl emailServiceImpl;

    private static final String LEAGUE_LOGO_SUBFOLDER = "leagues";
    private static final int DEFAULT_MAX_PLAYERS = 60;

    @Override
    @Transactional
    public LeagueDTO createLeague(CreateLeagueRequest request) throws IOException {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();

        // Validar que el usuario no tenga ya una liga principal
        if (currentPlayer.getLeagueId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya tienes una liga principal. No puedes crear otra.");
        }

        // Validar nombre único
        if (leagueRepository.existsByName(request.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una liga con ese nombre. Elige otro.");
        }

        // Crear liga (usando valores por defecto: visibilidad pública, maxPlayers = 60)
        League league = League.builder()
                .name(request.getName())
                .createdAt(LocalDateTime.now())
                .createdBy(currentPlayer)
                .plan(LeaguePlan.FREE)
                .isTrial(true)
                .trialEndDate(LocalDateTime.now().plusDays(30))
                .maxPlayers(DEFAULT_MAX_PLAYERS) // Siempre 60, no usar request.getMaxPlayers()
                .visibility(LeagueVisibility.PUBLIC) // ← IMPORTANTE: asignar visibilidad
                .build();



        league = leagueRepository.save(league);

        // Crear suscripción inicial
        subscriptionService.createInitialSubscription(league.getId());

        // Guardar logo si existe
        if (request.getLogo() != null && !request.getLogo().isEmpty()) {
            try {
                String logoPath = fileStorageService.guardarArchivo(
                        request.getLogo(),
                        league.getId(),
                        "logo",
                        "logo_league_" + league.getId()
                );
                league.setLogoPath(logoPath);
                league = leagueRepository.save(league);
            } catch (IOException e) {
                // Si falla el logo, eliminamos la liga para no dejar datos inconsistentes
                leagueRepository.deleteById(league.getId());
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error al guardar el logo. Intenta nuevamente.", e);
            }
        }

        // Asignar leagueId al player
        currentPlayer.setLeagueId(league.getId());
        playerRepository.save(currentPlayer);

        // Crear UserLeague como ADMIN
        UserLeague userLeague = UserLeague.builder()
                .id(new UserLeagueId(currentPlayer.getId(), league.getId()))
                .player(currentPlayer)
                .league(league)
                .role("ADMIN")
                .joinedAt(LocalDateTime.now())
                .build();
        userLeagueRepository.save(userLeague);

        log.info("Liga creada: {} (ID: {}) por usuario: {}", league.getName(), league.getId(), currentPlayer.getUserName());

        // Autenticar al usuario automáticamente (opcional pero recomendado)
        // Esto evita que tenga que volver a iniciar sesión después del registro


        return leagueMapper.toDto(league);
    }

    @Override
    public LeagueDTO getLeagueById(Long id) {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + id));
        return leagueMapper.toDto(league);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserLeagueDTO> getLeagueMembers(Long leagueId) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        log.info("getLeagueMembers: playerId = {}, leagueId = {}", currentPlayer.getId(), leagueId);
        if (!userLeagueRepository.existsByPlayerIdAndLeagueId(currentPlayer.getId(), leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta liga.");
        }
        // Usar método con JOIN FETCH para cargar el jugador junto con la relación
        List<UserLeague> members = userLeagueRepository.findByLeagueIdWithPlayer(leagueId);
        return userLeagueMapper.toDtoList(members);
    }

    @Override
    public List<LeagueDTO> getAllLeagues() {
        // Fase 1: solo la liga del usuario actual
        return List.of(getCurrentUserLeague());
    }

    @Override
    @Transactional
    public LeagueDTO updateLeague(Long id, UpdateLeagueRequest request) throws IOException {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + id));

        // Verificar que el usuario actual es ADMIN de esta liga
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(
                currentPlayer.getId(), id, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permisos para modificar esta liga.");
        }

        // Validar nombre único si se cambia
        if (request.getName() != null && !request.getName().isBlank() &&
                !request.getName().equals(league.getName())) {
            if (leagueRepository.existsByName(request.getName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ya existe otra liga con ese nombre.");
            }
            league.setName(request.getName());
        }

        if (request.getMaxPlayers() != null) {
            league.setMaxPlayers(request.getMaxPlayers());
        }

        if (request.getLogo() != null && !request.getLogo().isEmpty()) {
            // Eliminar logo anterior
            if (league.getLogoPath() != null) {
                fileStorageService.borrarArchivo(league.getLogoPath());
            }
            String logoPath = fileStorageService.guardarArchivo(
                    request.getLogo(),
                    league.getId(),               // leagueId
                    "logo",
                    "logo_league_" + league.getId()
            );
            league.setLogoPath(logoPath);
        }

        league = leagueRepository.save(league);
        return leagueMapper.toDto(league);
    }

    @Override
    @Transactional
    public void deleteLeague(Long id) {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + id));

        // Verificar que el usuario actual es ADMIN de esta liga
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(
                currentPlayer.getId(), id, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permisos para eliminar esta liga.");
        }

        // Eliminar logo si existe
        if (league.getLogoPath() != null) {
            fileStorageService.borrarArchivo(league.getLogoPath());
        }

        // Eliminar todas las relaciones UserLeague (cascade en BD o manual)
        List<UserLeague> members = userLeagueRepository.findByLeagueId(id);
        members.forEach(userLeagueRepository::delete);

        // Finalmente eliminar la liga
        leagueRepository.deleteById(league.getId());

        // Opcional: quitar leagueId del player creador? Podría ser que el player se quede sin liga,
        // pero en fase 1 no debería pasar porque solo tiene una liga.
        // Podríamos establecer leagueId = null en el player si es el creador, pero mejor dejarlo
        // y que el flujo normal impida que un usuario sin liga opere.

        log.info("Liga eliminada: ID {}", id);
    }




    @Override
    public void incrementPlayerCount(Long leagueId) {
        // No necesario, se verifica en el momento de agregar.
    }



    @Override
    @Transactional(readOnly = true)
    public List<UserLeagueDTO> getPublicLeagueMembers(Long leagueId) {
        List<UserLeague> members = userLeagueRepository.findByLeagueId(leagueId);
        return userLeagueMapper.toDtoList(members);
    }

    @Override
    @Transactional(readOnly = true)
    public LeagueDTO getPublicLeagueById(Long id) {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        return leagueMapper.toDto(league);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeagueDTO> searchPublicLeagues(String query) {
        List<League> leagues;
        if (query == null || query.isBlank()) {
            leagues = leagueRepository.findAllByVisibility(LeagueVisibility.PUBLIC);
        } else {
            leagues = leagueRepository.findByNameContainingIgnoreCaseAndVisibility(query, LeagueVisibility.PUBLIC);
        }
        return leagues.stream().map(league -> {
            LeagueDTO dto = leagueMapper.toDto(league);
            dto.setMiembrosCount((int) userLeagueRepository.countByLeagueId(league.getId()));
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LeagueDTO toggleVisibility(Long leagueId) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        // Verificar permisos: el usuario actual debe ser ADMIN de esta liga
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(currentPlayer.getId(), leagueId, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para modificar esta liga.");
        }

        // Verificar que el plan sea PREMIUM (o que tenga el paquete de 120 jugadores)
        if (!"PREMIUM".equals(league.getPlan().name())) { // Ajusta según tu lógica
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo las ligas PREMIUM pueden ser privadas.");
        }

        // Cambiar visibilidad
        if (league.getVisibility() == LeagueVisibility.PUBLIC) {
            league.setVisibility(LeagueVisibility.PRIVATE);
        } else {
            league.setVisibility(LeagueVisibility.PUBLIC);
        }

        league = leagueRepository.save(league);
        return leagueMapper.toDto(league);
    }

    @Override
    public List<League> findAllByVisibility(LeagueVisibility visibility) {
        return leagueRepository.findAllByVisibility(visibility);
    }

    @Override
    public List<LeagueDTO> getPublicLeagues() {
        List<League> leagues = leagueRepository.findAllByVisibility(LeagueVisibility.PUBLIC); // Necesitas este método en el repo
        return leagues.stream().map(league -> {
            LeagueDTO dto = leagueMapper.toDto(league);
            dto.setMiembrosCount((int) userLeagueRepository.countByLeagueId(league.getId()));
            return dto;
        }).collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    @Override
    public List<LeagueDTO> searchLeagues(String query) {
        List<League> leagues;
        if (query == null || query.isBlank()) {
            leagues = leagueRepository.findAll();
        } else {
            leagues = leagueRepository.findByNameContainingIgnoreCase(query);
        }
        return leagues.stream()
                .map(league -> {
                    LeagueDTO dto = leagueMapper.toDto(league);
                    System.out.println("Liga: " + dto.getName() + ", visibility: " + dto.getVisibility());
                    dto.setMiembrosCount((int) userLeagueRepository.countByLeagueId(dto.getId()));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    public boolean canAddPlayer(Long leagueId) {
        Subscription activeSub = subscriptionService.getActiveSubscription(leagueId);
        PlanLimits limits = planLimitsService.getLimitsForPlan(activeSub.getPlan());
        long currentPlayers = userLeagueRepository.countByLeagueId(leagueId);
        return currentPlayers < limits.getMaxPlayers();
    }

    @Override
    @Transactional
    public void promoteToAdmin(Long playerId) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        UserLeague userLeague = userLeagueRepository.findById(new UserLeagueId(playerId, leagueId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El jugador no pertenece a la liga"));
        userLeague.setRole("ADMIN");
        userLeagueRepository.save(userLeague);
        log.info("Jugador {} promovido a admin en liga {}", playerId, leagueId);
    }

    public boolean isCurrentUserAdminOfLeague(Long leagueId) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        return userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(
                currentPlayer.getId(), leagueId, "ADMIN");
    }

    @Override
    @Transactional
    public void revokeAdmin(Long playerId) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        UserLeague userLeague = userLeagueRepository.findById(new UserLeagueId(playerId, leagueId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El jugador no pertenece a la liga"));

        long adminCount = userLeagueRepository.countByLeagueIdAndRole(leagueId, "ADMIN");
        if (adminCount <= 1 && "ADMIN".equals(userLeague.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes revocar al último administrador");
        }

        userLeague.setRole("MEMBER");
        userLeagueRepository.save(userLeague);
        log.info("Admin {} revocado en liga {}", playerId, leagueId);
    }

    @Transactional
    @Override
    public void updatePlan(LeaguePlan nuevoPlan) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        subscriptionService.updatePlan(leagueId, nuevoPlan);
    }

    @Override
    @Transactional(readOnly = true)
    public LeagueDTO getCurrentUserLeague() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (leagueId == null) {
            return null;
        }
        // Usar un método de repositorio que haga JOIN FETCH para cargar createdBy
        League league = leagueRepository.findByIdWithDetails(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + leagueId));
        return leagueMapper.toDto(league);
    }

    @Override
    @Transactional
    public String crearNuevoAdministrador(CrearAdminRequest request, Long leagueId) {
        log.info("Iniciando creación de nuevo administrador para liga ID: {}", leagueId);

        // Validar si el username ya existe
        Optional<Player> existingByUsername = playerRepository.findByUserName(request.getUserName());
        if (existingByUsername.isPresent()) {
            log.warn("Username '{}' ya existe", request.getUserName());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El nombre de usuario '" + request.getUserName() + "' ya está registrado.");
        }

        // Validar si el email ya existe
        Optional<Player> existingByEmail = playerRepository.findByPersonalDataEmail(request.getEmail());
        if (existingByEmail.isPresent()) {
            log.warn("Email '{}' ya existe", request.getEmail());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El correo electrónico '" + request.getEmail() + "' ya está registrado por otro usuario.");
        }

        // Crear nuevo jugador
        Player player = new Player();
        player.setUserName(request.getUserName());
        player.setName(request.getName());
        player.setLastName(request.getLastName());

        PersonalData personalData = new PersonalData();
        personalData.setEmail(request.getEmail());
        personalData.setTelefono(request.getTelefono());

        String passwordGenerada = generateRandomPassword();
        personalData.setPassword(passwordEncoder.encode(passwordGenerada));
        personalData.setTermsAccepted(false);

        player.setPersonalData(personalData);
        player.setRole(RoleType.USER);
        player.setRegistrationDate(LocalDateTime.now());
        player.setLeagueId(leagueId);

        // Guardar con manejo de posibles condiciones de carrera (duplicados justo después de validar)
        try {
            player = playerRepository.save(player);
            log.info("Nuevo player creado con ID: {}", player.getId());
        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar player: {}", e.getMessage());
            // Determinar cuál restricción se violó
            if (e.getMessage().toLowerCase().contains("username")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El nombre de usuario '" + request.getUserName() + "' ya está registrado.");
            } else if (e.getMessage().toLowerCase().contains("email")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El correo electrónico '" + request.getEmail() + "' ya está registrado por otro usuario.");
            } else {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Error al guardar: posible duplicado de datos.");
            }
        }

        // Crear relación UserLeague con rol ADMIN
        UserLeague userLeague = new UserLeague();
        userLeague.setId(new UserLeagueId(player.getId(), leagueId));
        userLeague.setPlayer(player);
        userLeague.setLeague(leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada")));
        userLeague.setRole("ADMIN");
        userLeague.setJoinedAt(LocalDateTime.now());

        try {
            userLeagueRepository.save(userLeague);
            log.info("UserLeague guardado: playerId={}, leagueId={}, role=ADMIN", player.getId(), leagueId);
        } catch (Exception e) {
            log.error("Error al guardar UserLeague: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al asignar rol de administrador.");
        }

        // Enviar email con credenciales
        try {
            emailServiceImpl.enviarCredenciales(request.getEmail(), request.getUserName(), passwordGenerada);
            log.info("Email enviado exitosamente a: {}", request.getEmail());
        } catch (Exception e) {
            log.error("No se pudo enviar el email a {}: {}", request.getEmail(), e.getMessage());
            // No lanzamos excepción para no revertir la transacción, pero logueamos
        }

        log.info("Proceso completado exitosamente. Nuevo administrador: {}", request.getUserName());
        return passwordGenerada;
    }

    private String generateRandomPassword() {
        int length = 8;
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(length);
        Random random = new Random();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}