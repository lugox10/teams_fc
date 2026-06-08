package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.leagueDTO.*;
import com.lugo.teams_fc.application.mapper.LeagueMapper;
import com.lugo.teams_fc.application.mapper.UserLeagueMapper;
import com.lugo.teams_fc.application.service.services.EmailService;
import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.application.service.services.PlanLimitsService;
import com.lugo.teams_fc.application.service.services.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
    private final EmailService emailService; // Solo la interfaz, no la implementación concreta

    // Límite temporal para la entidad League antes de actualizar con la suscripción
    private static final int DEFAULT_MAX_PLAYERS = 40;

    // ----------------------------------------------------------------------
    // Creación de liga
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public LeagueDTO createLeague(CreateLeagueRequest request) throws IOException {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();

        if (currentPlayer.getLeagueId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya tienes una liga principal. No puedes crear otra.");
        }

        if (leagueRepository.existsByName(request.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una liga con ese nombre. Elige otro.");
        }

        League league = League.builder()
                .name(request.getName())
                .createdAt(LocalDateTime.now())
                .createdBy(currentPlayer)
                .maxPlayers(DEFAULT_MAX_PLAYERS)
                .visibility(LeagueVisibility.PUBLIC)
                .build();

        league = leagueRepository.save(league);

        // Crear suscripción inicial (FREE)
        subscriptionService.createInitialSubscription(league.getId());

        // Actualizar maxPlayers desde la suscripción
        Subscription subscription = subscriptionService.getActiveSubscription(league.getId());
        if (subscription != null && subscription.getMaxPlayers() != null) {
            league.setMaxPlayers(subscription.getMaxPlayers());
            league = leagueRepository.save(league);
        }

        // Guardar logo si existe
        // Guardar logo si existe
        if (request.getLogo() != null && !request.getLogo().isEmpty()) {
            String logoPath = fileStorageService.guardarArchivo(
                    request.getLogo(),
                    league.getId(),
                    "logo",
                    "logo_league_" + league.getId()
            );
            // Almacenar solo el nombre (ya sin ruta)
            league.setLogoPath(logoPath);
            league = leagueRepository.save(league);
            log.info("Logo guardado: {}", logoPath);
        }

        // Asignar leagueId al player (administrador)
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

        return leagueMapper.toDto(league);
    }

    // ----------------------------------------------------------------------
    // Consultas básicas
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public LeagueDTO getLeagueById(Long id) {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + id));
        return leagueMapper.toDto(league);
    }

    @Override
    @Transactional(readOnly = true)
    public LeagueDTO getCurrentUserLeague() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (leagueId == null) {
            return null;
        }
        League league = leagueRepository.findByIdWithDetails(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + leagueId));
        return leagueMapper.toDto(league);
    }

    @Override
    public List<LeagueDTO> getAllLeagues() {
        // Fase 1: solo la liga del usuario actual
        return List.of(getCurrentUserLeague());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserLeagueDTO> getLeagueMembers(Long leagueId) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueId(currentPlayer.getId(), leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta liga.");
        }
        List<UserLeague> members = userLeagueRepository.findByLeagueIdWithPlayer(leagueId);
        return userLeagueMapper.toDtoList(members);
    }

    // ----------------------------------------------------------------------
    // Actualización y eliminación
    // ----------------------------------------------------------------------
// En LeagueServiceImpl.updateLeague
    @Override
    @Transactional
    public LeagueDTO updateLeague(Long id, UpdateLeagueRequest request) throws IOException {
        League league = leagueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Liga no encontrada con ID: " + id));

        // Verificar que el usuario actual es ADMIN
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(currentPlayer.getId(), id, "ADMIN")) {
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

        // VALIDACIÓN DE VISIBILIDAD SEGÚN PLAN
        if (request.getVisibility() != null &&
                !request.getVisibility().equals(league.getVisibility())) {

            // Si está intentando cambiar a PRIVADA
            if (request.getVisibility() == LeagueVisibility.PRIVATE) {
                Subscription subscription = subscriptionService.getActiveSubscription(id);
                PlanLimits limits = planLimitsService.getLimitsForPlan(subscription.getPlan());

                if (!limits.isPrivateLeaguesAllowed()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Tu plan actual (" + subscription.getPlan() + ") no permite ligas privadas. " +
                                    "Mejora a PRO, ELITE o PREMIUM para hacer tu liga privada.");
                }
            }

            league.setVisibility(request.getVisibility());
        }

        // Manejo del logo...
        if (request.getLogo() != null && !request.getLogo().isEmpty()) {
            if (league.getLogoPath() != null) {
                fileStorageService.borrarArchivo(league.getLogoPath());
            }
            String logoPath = fileStorageService.guardarArchivo(
                    request.getLogo(),
                    league.getId(),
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

        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(currentPlayer.getId(), id, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permisos para eliminar esta liga.");
        }

        // Eliminar logo si existe
        if (league.getLogoPath() != null) {
            fileStorageService.borrarArchivo(league.getLogoPath());
        }

        // Eliminar relaciones UserLeague
        List<UserLeague> members = userLeagueRepository.findByLeagueId(id);
        members.forEach(userLeagueRepository::delete);

        // Eliminar la liga
        leagueRepository.deleteById(id);
        log.info("Liga eliminada: ID {}", id);
    }

    // ----------------------------------------------------------------------
    // Validación de límites (delegan en SubscriptionService)
    // ----------------------------------------------------------------------
    @Override
    public boolean canAddPlayer(Long leagueId) {
        return subscriptionService.canAddPlayer(leagueId);
    }

    @Override
    public void incrementPlayerCount(Long leagueId) {
        // No necesario; se valida en el momento de agregar
    }

    // ----------------------------------------------------------------------
    // Gestión de visibilidad
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public LeagueDTO toggleVisibility(Long leagueId) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(currentPlayer.getId(), leagueId, "ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para modificar esta liga.");
        }

        // Verificar que la suscripción permita ligas privadas
        Subscription subscription = league.getSubscription();
        if (subscription == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "La liga no tiene suscripción asociada");
        }
        PlanLimits limits = planLimitsService.getLimitsForPlan(subscription.getPlan());
        if (!limits.isPrivateLeaguesAllowed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tu plan actual no permite ligas privadas. Mejora a un plan superior.");
        }

        league.setVisibility(league.getVisibility() == LeagueVisibility.PUBLIC ?
                LeagueVisibility.PRIVATE : LeagueVisibility.PUBLIC);
        leagueRepository.save(league);
        return leagueMapper.toDto(league);
    }

    // ----------------------------------------------------------------------
    // Gestión de planes (delegan en SubscriptionService)
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public void updatePlan(SubscriptionPlan nuevoPlan) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        // Por defecto acumulamos partidos (true) – puedes ajustar según UX
        subscriptionService.updatePlan(leagueId, nuevoPlan, true);
    }

    // ----------------------------------------------------------------------
    // Métodos públicos de consulta de ligas
    // ----------------------------------------------------------------------
    // En LeagueService
// En LeagueServiceImpl.java - Versión sin modificar repository
    @Override
    @Transactional(readOnly = true)
    public List<LeagueDTO> getPublicLeagues() {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        List<League> leagues;

        if (currentPlayer != null) {
            // Usuario autenticado: obtener ligas públicas
            List<League> publicLeagues = leagueRepository.findAllByVisibility(LeagueVisibility.PUBLIC);

            // Obtener ligas privadas donde es miembro
            List<UserLeague> myLeagues = userLeagueRepository.findByPlayerId(currentPlayer.getId());
            List<League> myPrivateLeagues = myLeagues.stream()
                    .map(UserLeague::getLeague)
                    .filter(league -> league.getVisibility() == LeagueVisibility.PRIVATE)
                    .collect(Collectors.toList());

            // Combinar
            leagues = new ArrayList<>();
            leagues.addAll(publicLeagues);
            leagues.addAll(myPrivateLeagues);
            // Eliminar duplicados (por si acaso)
            leagues = leagues.stream().distinct().collect(Collectors.toList());
        } else {
            // Usuario no autenticado: solo ligas públicas
            leagues = leagueRepository.findAllByVisibility(LeagueVisibility.PUBLIC);
        }

        return leagues.stream().map(league -> {
            LeagueDTO dto = leagueMapper.toDto(league);
            dto.setMiembrosCount((int) userLeagueRepository.countByLeagueId(league.getId()));
            return dto;
        }).collect(Collectors.toList());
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
    public List<League> findAllByVisibility(LeagueVisibility visibility) {
        return leagueRepository.findAllByVisibility(visibility);
    }

    @Override
    @Transactional(readOnly = true)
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
                    dto.setMiembrosCount((int) userLeagueRepository.countByLeagueId(league.getId()));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------------
    // Gestión de administradores
    // ----------------------------------------------------------------------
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

    @Override
    @Transactional
    public void revokeAdmin(Long playerId) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();

        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        // No se puede revocar al creador de la liga
        if (league.getCreatedBy() != null && league.getCreatedBy().getId().equals(playerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes revocar al creador de la liga");
        }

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

    @Override
    public boolean isCurrentUserAdminOfLeague(Long leagueId) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        return userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(
                currentPlayer.getId(), leagueId, "ADMIN");
    }

    // ----------------------------------------------------------------------
    // Creación de nuevo administrador (invitación)
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public String crearNuevoAdministrador(CrearAdminRequest request, Long leagueId) {
        log.info("Iniciando creación de nuevo administrador para liga ID: {}", leagueId);

        // 1. Validar que la liga exista
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        // 2. Validar username único
        if (playerRepository.findByUserName(request.getUserName()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El nombre de usuario '" + request.getUserName() + "' ya está registrado.");
        }

        // 3. Validar email único
        if (playerRepository.findByPersonalDataEmail(request.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El correo electrónico '" + request.getEmail() + "' ya está registrado por otro usuario.");
        }

        // 4. Crear nuevo jugador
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

        try {
            player = playerRepository.save(player);
            log.info("Nuevo player creado con ID: {}", player.getId());
        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar player: {}", e.getMessage());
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

        // 5. VALIDACIÓN ADICIONAL: asegurar que este jugador no pertenezca ya a otra liga
        // (Útil si por error el player ya existía o se reutiliza el método en el futuro)
        if (userLeagueRepository.existsByPlayerId(player.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El jugador ya pertenece a una liga. No puede ser administrador de otra.");
        }

        // 6. Crear relación UserLeague con rol ADMIN
        UserLeague userLeague = UserLeague.builder()
                .id(new UserLeagueId(player.getId(), leagueId))
                .player(player)
                .league(league)
                .role("ADMIN")
                .joinedAt(LocalDateTime.now())
                .build();

        try {
            userLeagueRepository.save(userLeague);
            log.info("UserLeague guardado: playerId={}, leagueId={}, role=ADMIN", player.getId(), leagueId);
        } catch (DataIntegrityViolationException e) {
            // Captura la violación de la restricción única (player_id único)
            log.error("Error de integridad al guardar UserLeague: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El jugador ya está asociado a otra liga. No se puede asignar a esta.");
        } catch (Exception e) {
            log.error("Error inesperado al guardar UserLeague: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al asignar rol de administrador.");
        }

        // 7. Enviar email con credenciales
        try {
            emailService.enviarCredenciales(request.getEmail(), request.getUserName(), passwordGenerada);
            log.info("Email enviado exitosamente a: {}", request.getEmail());
        } catch (Exception e) {
            log.error("No se pudo enviar el email a {}: {}", request.getEmail(), e.getMessage());
            // No lanzamos excepción aquí para no interrumpir el flujo; el administrador ya está creado.
        }

        log.info("Proceso completado exitosamente. Nuevo administrador: {}", request.getUserName());
        return passwordGenerada;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserLeagueDTO> getLeagueMembers(Long leagueId, Pageable pageable) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        if (!userLeagueRepository.existsByPlayerIdAndLeagueId(currentPlayer.getId(), leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta liga.");
        }
        Page<UserLeague> membersPage = userLeagueRepository.findByLeagueIdWithPlayer(leagueId, pageable);
        return membersPage.map(userLeagueMapper::toDto);
    }

    @Override
    public boolean isUserMemberOfLeague(Long userId, Long leagueId) {
        return userLeagueRepository.existsByPlayerIdAndLeagueId(userId, leagueId);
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

    // Helper (opcional) para obtener suscripción activa
    private Subscription getActiveSubscriptionOrThrow(Long leagueId) {
        return subscriptionService.getActiveSubscription(leagueId);
    }
}