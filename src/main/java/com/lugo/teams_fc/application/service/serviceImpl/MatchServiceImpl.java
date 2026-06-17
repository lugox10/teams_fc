package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.mapper.*;
import com.lugo.teams_fc.application.service.services.MatchService;
import com.lugo.teams_fc.application.service.services.PlanLimitsService;
import com.lugo.teams_fc.application.service.services.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MatchServiceImpl implements MatchService {

    private static final Logger log = LoggerFactory.getLogger(MatchServiceImpl.class);
    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final TeamRepository teamRepo;
    private final PlayerStatsRepository statsRepo;
    private final TeamMapper teamMapper;
    private final MatchMapper matchMapper;
    private final ActiveLeagueService activeLeagueService;
    private final SubscriptionService subscriptionService;
    private final PlanLimitsService planLimitsService;
    private final NotificacionService notificacionService;  // <-- NUEVO: Servicio de notificaciones

    public MatchServiceImpl(
            MatchRepository matchRepo,
            ParticipationPlayerRepository participationRepo,
            TeamRepository teamRepo,
            PlayerStatsRepository statsRepo,
            TeamMapper teamMapper,
            MatchMapper matchMapper,
            ActiveLeagueService activeLeagueService,
            SubscriptionService subscriptionService,
            PlanLimitsService planLimitsService,
            NotificacionService notificacionService) {   // <-- Añadido al constructor
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
        this.activeLeagueService = activeLeagueService;
        this.subscriptionService = subscriptionService;
        this.planLimitsService = planLimitsService;
        this.notificacionService = notificacionService;   // <-- Asignación
    }

    // ----------------------------------------------------------------------
    // Ver encuentro actual (ACTUAL) de la liga activa
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay encuentro activo en tu liga."));

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        List<ParticipationPlayerDTO> jugadoresDTO = confirmados.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        Map<Long, List<ParticipationPlayerDTO>> jugadoresPorEquipo = confirmados.stream()
                .collect(Collectors.groupingBy(
                        pp -> pp.getEquipo() != null ? pp.getEquipo().getId() : -1L,
                        Collectors.mapping(ParticipationPlayerMapper::toDTO, Collectors.toList())
                ));

        List<TeamDTO> equipos = new ArrayList<>();
        if (match.getEquipoA() != null) {
            equipos.add(teamMapper.toDTO(
                    match.getEquipoA(),
                    jugadoresPorEquipo.getOrDefault(match.getEquipoA().getId(), List.of())
            ));
        }
        if (match.getEquipoB() != null) {
            equipos.add(teamMapper.toDTO(
                    match.getEquipoB(),
                    jugadoresPorEquipo.getOrDefault(match.getEquipoB().getId(), List.of())
            ));
        }

        return SeeCurrentMeetingDTO.builder()
                .id(match.getId())
                .fecha(match.getFecha())
                .jornada(match.getJornada())
                .ubicacion(match.getUbicacion())
                .horaInicio(match.getHoraInicio())
                .duracion(match.getDuracion())
                .tipoDeCancha(match.getTipoDeCancha())
                .fotoCancha(match.getFotoCancha())
                .observaciones(match.getObservaciones())
                .equipos(equipos)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SeeCurrentMeetingDTO> verEncuentroActualPorLiga(Long ligaId) {
        // 1. Validación temprana (ya existente)
        if (ligaId == null) {
            log.debug("verEncuentroActualPorLiga llamado con ligaId null");
            return Optional.empty();
        }

        log.debug("Buscando encuentro ACTUAL para ligaId = {}", ligaId);

        // 2. Obtener encuentro (una sola vez)
        Optional<Match> matchOpt = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, ligaId);
        if (matchOpt.isEmpty()) {
            log.debug("No se encontró encuentro ACTUAL para ligaId {}", ligaId);
            return Optional.empty();
        }

        Match match = matchOpt.get();
        log.debug("Encuentro encontrado ID = {}", match.getId());

        // 3. Obtener confirmados (usar cache si está disponible, por simplicidad lo dejamos así)
        List<ParticipationPlayer> confirmados;
        try {
            confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                    .stream()
                    .filter(ParticipationPlayer::isAsistenciaConfirmada)
                    .toList();
        } catch (Exception e) {
            log.error("Error al obtener participantes confirmados para encuentro ID {}: {}", match.getId(), e.getMessage());
            return Optional.empty();
        }

        // 4. Construcción del DTO usando funciones auxiliares (mejor legibilidad)
        Map<Long, List<ParticipationPlayerDTO>> jugadoresPorEquipo = confirmados.stream()
                .collect(Collectors.groupingBy(
                        pp -> pp.getEquipo() != null ? pp.getEquipo().getId() : -1L,
                        Collectors.mapping(ParticipationPlayerMapper::toDTO, Collectors.toList())
                ));

        List<TeamDTO> equipos = new ArrayList<>();
        if (match.getEquipoA() != null) {
            equipos.add(teamMapper.toDTO(
                    match.getEquipoA(),
                    jugadoresPorEquipo.getOrDefault(match.getEquipoA().getId(), List.of())
            ));
        }
        if (match.getEquipoB() != null) {
            equipos.add(teamMapper.toDTO(
                    match.getEquipoB(),
                    jugadoresPorEquipo.getOrDefault(match.getEquipoB().getId(), List.of())
            ));
        }

        // 5. Construcción y retorno del DTO
        return Optional.of(SeeCurrentMeetingDTO.builder()
                .id(match.getId())
                .fecha(match.getFecha())
                .jornada(match.getJornada())
                .ubicacion(match.getUbicacion())
                .horaInicio(match.getHoraInicio())
                .duracion(match.getDuracion())
                .tipoDeCancha(match.getTipoDeCancha())
                .fotoCancha(match.getFotoCancha())
                .observaciones(match.getObservaciones())
                .equipos(equipos)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Match> verEncuentroSegunCrud() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
    }

    // ----------------------------------------------------------------------
    // Listar confirmados del encuentro actual
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Optional<Match> matchOpt = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
        if (matchOpt.isEmpty()) {
            return Collections.emptyList();
        }
        Match match = matchOpt.get();
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        return participaciones.stream()
                .map(p -> {
                    JugadorParaRegistroDTO dto = new JugadorParaRegistroDTO();

                    // Datos del jugador (registrado o invitado)
                    if (p.getJugador() != null) {
                        dto.setUserName(p.getJugador().getUserName());
                        dto.setNombreCompleto(p.getJugador().getName() + " " + p.getJugador().getLastName());
                        dto.setPosicionDeJuego(p.getJugador().getPlayingPosition());
                    } else {
                        dto.setUserName(p.getInvitadoUsername());
                        dto.setNombreCompleto(p.getInvitadoNombre() + " " + p.getInvitadoApellido());
                        dto.setPosicionDeJuego(p.getPosicionDeJuego()); // la posición que eligió en el partido
                    }

                    // Datos del equipo
                    dto.setEquipoId(p.getEquipo() != null ? p.getEquipo().getId() : null);
                    dto.setEquipoNombre(p.getEquipo() != null ? p.getEquipo().getNombre() : null);

                    // Estadísticas actuales (si ya tienen)
                    dto.setGoles(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
                    dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

                    return dto;
                })
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------------
    // Crear encuentro
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public Match crearEncuentro(MatchDTO dto) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        Long leagueId = activeLeagueService.getCurrentLeagueId();

        MatchQuotaInfo quota = subscriptionService.getMatchQuotaInfo(leagueId);
        if (quota.getRemainingMatches() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    String.format("No tienes partidos disponibles en tu plan. Partidos restantes: %d",
                            quota.getRemainingMatches()));
        }

        if (dto.getFecha().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes crear partidos en fechas pasadas.");
        }

        Match nuevo = crearEntidadMatchBase(dto);
        nuevo.setLeagueId(leagueId);
        nuevo.setCreatedBy(currentPlayer);
        nuevo.setEstado(EstadoEncuentro.PENDIENTE);
        if (dto.getMatchFormat() != null) {
            nuevo.setMatchFormat(dto.getMatchFormat());
        }
        nuevo = matchRepo.save(nuevo);

        String nombreA = dto.getEquipoA() != null ? dto.getEquipoA().getNombre() : "Equipo A";
        String obsA = dto.getEquipoA() != null ? dto.getEquipoA().getObservacionesTeam() : "";
        String nombreB = dto.getEquipoB() != null ? dto.getEquipoB().getNombre() : "Equipo B";
        String obsB = dto.getEquipoB() != null ? dto.getEquipoB().getObservacionesTeam() : "";

        Team equipoA = crearEquipo(nombreA, obsA, nuevo);
        Team equipoB = crearEquipo(nombreB, obsB, nuevo);
        equipoA.setLeagueId(leagueId);
        equipoB.setLeagueId(leagueId);
        equipoA = teamRepo.save(equipoA);
        equipoB = teamRepo.save(equipoB);

        nuevo.setEquipoA(equipoA);
        nuevo.setEquipoB(equipoB);

        Match saved = matchRepo.save(nuevo);

        subscriptionService.consumeMatch(leagueId);

        return saved;
    }

    private Match crearEntidadMatchBase(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setHoraInicio(dto.getHoraInicio());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        match.setFotoCancha(dto.getRutaFotoCancha());
        match.setObservaciones(dto.getObservaciones());
        match.setGolesEquipoA(Optional.ofNullable(dto.getGolesEquipoA()).orElse(0));
        match.setGolesEquipoB(Optional.ofNullable(dto.getGolesEquipoB()).orElse(0));
        return match;
    }

    private Team crearEquipo(String nombre, String observacionesTeam, Match match) {
        Team team = new Team();
        team.setNombre(Optional.ofNullable(nombre).orElse("Equipo"));
        team.setEncuentro(match);
        team.setTotalGolesMarcados(0);
        team.setObservacionesTeam(Optional.ofNullable(observacionesTeam).orElse(""));
        return team;
    }

    // ----------------------------------------------------------------------
    // Actualizar encuentro (con notificación)
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match existente = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));
        if (!existente.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar este encuentro.");
        }
        // Solo se permite editar si el partido está ACTUAL
        if (existente.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "⚠️ Solo se puede editar el encuentro actual.");
        }

        EstadoEncuentro estadoOriginal = existente.getEstado();

        // Validar cambios de estado
        if (dto.getEstado() != null && !dto.getEstado().equals(estadoOriginal)) {
            if (dto.getEstado() == EstadoEncuentro.FINALIZADO) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "❌ No se puede finalizar un encuentro desde esta acción. Utiliza el modal de estadísticas.");
            }
            if (dto.getEstado() == EstadoEncuentro.ACTUAL) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "❌ Para marcar un encuentro como ACTUAL, utiliza el botón 'Marcar Actual' en el panel.");
            }
            // Si es CANCELADO, se permite porque ya está en ACTUAL
        }

        // Guardar copia antes de modificar (para detectar cambios)
        Match antes = clonarMatchParaComparacion(existente);

        // Actualizar campos básicos
        existente.setFecha(dto.getFecha());
        existente.setJornada(dto.getJornada());
        existente.setHoraInicio(dto.getHoraInicio());
        existente.setUbicacion(dto.getUbicacion());
        existente.setTipoDeCancha(dto.getTipoDeCancha());
        existente.setDuracion(dto.getDuracion());
        existente.setClima(dto.getClima());
        existente.setFotoCancha(dto.getRutaFotoCancha());
        existente.setObservaciones(dto.getObservaciones());

        if (dto.getMatchFormat() != null) {
            existente.setMatchFormat(dto.getMatchFormat());
        }

        if (existente.getEquipoA() != null && dto.getEquipoA() != null) {
            existente.getEquipoA().setNombre(dto.getEquipoA().getNombre());
            existente.getEquipoA().setObservacionesTeam(dto.getEquipoA().getObservacionesTeam());
        }
        if (existente.getEquipoB() != null && dto.getEquipoB() != null) {
            existente.getEquipoB().setNombre(dto.getEquipoB().getNombre());
            existente.getEquipoB().setObservacionesTeam(dto.getEquipoB().getObservacionesTeam());
        }

        // Actualizar estado (ya validado)
        existente.setEstado(dto.getEstado());

        Match actualizado = matchRepo.save(existente);

        // Notificar actualización a los jugadores confirmados
        String cambios = construirMensajeCambios(antes, actualizado);
        List<Player> destinatarios = obtenerJugadoresConfirmados(actualizado.getId());
        List<DatosNotificacionJugador> destinatariosDTO = convertirJugadoresADTO(destinatarios);
        notificacionService.enviarActualizacionEncuentro(actualizado, destinatariosDTO, cambios);


        return actualizado;
    }

    @Override
    @Transactional
    public void eliminarEncuentro(Long id) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró el encuentro con ID: " + id));
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para eliminar este encuentro.");
        }

        // Validar que solo se pueda cancelar si está ACTUAL
        if (match.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "❌ Solo se puede cancelar un encuentro en estado ACTUAL.");
        }

        // Cambiar estado a CANCELADO
        match.setEstado(EstadoEncuentro.CANCELADO);
        matchRepo.save(match);

        // Notificar cancelación a los jugadores confirmados
        List<Player> destinatarios = obtenerJugadoresConfirmados(match.getId());
        List<DatosNotificacionJugador> destinatariosDTO = convertirJugadoresADTO(destinatarios);
        notificacionService.enviarCancelacionEncuentro(match, destinatariosDTO);
    }
    // ----------------------------------------------------------------------
    // Cerrar encuentro actual (solo lectura)
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public MatchDetalleDTO cerrarEncuentroActual() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay encuentro activo en tu liga."));

        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());

        Map<PlayingPosition, Long> cantidadPorPosicion = participaciones.stream()
                .filter(p -> p.getPosicionDeJuego() != null)
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO dto = matchMapper.toDetalleDTO(match, jugadoresDTO);
        dto.setCantidadPorPosicion(cantidadPorPosicion);
        return dto;
    }

    // ----------------------------------------------------------------------
    // Cerrar y registrar estadísticas (finalizar encuentro) con notificación
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));

        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar este encuentro.");
        }

        if (match.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El encuentro ya fue cerrado");
        }

        actualizarParticipacionesYStats(encuentroId, cierreDto.getEstadisticas());

        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        int golesEquipoA = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoA()))
                .mapToInt(p -> p.getGolesMarcados() == null ? 0 : p.getGolesMarcados())
                .sum();
        int golesEquipoB = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoB()))
                .mapToInt(p -> p.getGolesMarcados() == null ? 0 : p.getGolesMarcados())
                .sum();

        if (golesEquipoA > golesEquipoB) {
            match.getEquipoA().setResultado(ResultadoEquipo.GANO);
            match.getEquipoB().setResultado(ResultadoEquipo.PERDIO);
        } else if (golesEquipoB > golesEquipoA) {
            match.getEquipoB().setResultado(ResultadoEquipo.GANO);
            match.getEquipoA().setResultado(ResultadoEquipo.PERDIO);
        } else {
            match.getEquipoA().setResultado(ResultadoEquipo.EMPATE);
            match.getEquipoB().setResultado(ResultadoEquipo.EMPATE);
        }

        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        match.setObservaciones(cierreDto.getObservacionesGenerales());
        match.setEstado(EstadoEncuentro.FINALIZADO);
        matchRepo.save(match);

        if (match.getEquipoA() != null) {
            match.getEquipoA().setTotalGolesMarcados(golesEquipoA);
            match.getEquipoA().setObservacionesTeam(cierreDto.getObservacionesEquipoA());
            teamRepo.save(match.getEquipoA());
        }
        if (match.getEquipoB() != null) {
            match.getEquipoB().setTotalGolesMarcados(golesEquipoB);
            match.getEquipoB().setObservacionesTeam(cierreDto.getObservacionesEquipoB());
            teamRepo.save(match.getEquipoB());
        }

        actualizarStatsResultadoJugadores(match);

        // ========== NUEVO: Notificar finalización a los jugadores confirmados ==========

        String resultado = golesEquipoA + " - " + golesEquipoB;
        List<Player> destinatarios = obtenerJugadoresConfirmados(match.getId());
        List<DatosNotificacionJugador> destinatariosDTO = convertirJugadoresADTO(destinatarios);
        notificacionService.enviarFinalizacionEncuentro(match, destinatariosDTO, resultado);
        // ===============================================================================

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO detalle = matchMapper.toDetalleDTO(match, jugadoresDTO);
        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayerDTO::getPosicionDeJuego,
                        Collectors.counting()
                ));
        detalle.setCantidadPorPosicion(conteo);
        return detalle;
    }

    // ----------------------------------------------------------------------
    // Guardar estadísticas parcialmente (sin cerrar)
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public void guardarEstadisticasDelEncuentro(Long encuentroId, EncuentroCierreDTO dto) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));

        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar este encuentro.");
        }

        actualizarParticipacionesYStats(encuentroId, dto.getEstadisticas());

        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        int golesEquipoA = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoA()))
                .mapToInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .sum();
        int golesEquipoB = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoB()))
                .mapToInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .sum();

        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        matchRepo.save(match);

        if (match.getEquipoA() != null) {
            match.getEquipoA().setTotalGolesMarcados(golesEquipoA);
            teamRepo.save(match.getEquipoA());
        }
        if (match.getEquipoB() != null) {
            match.getEquipoB().setTotalGolesMarcados(golesEquipoB);
            teamRepo.save(match.getEquipoB());
        }

        actualizarStatsResultadoJugadores(match);
    }

    // ----------------------------------------------------------------------
    // Métodos auxiliares de estadísticas
    // ----------------------------------------------------------------------
    @Transactional
    protected void actualizarParticipacionesYStats(Long encuentroId, List<RegistroEstadisticasPorUsernameDTO> estadisticas) {
        if (estadisticas == null) return;

        // Obtener todas las participaciones del encuentro (una sola consulta)
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        for (RegistroEstadisticasPorUsernameDTO stat : estadisticas) {
            String userName = stat.getUserName();
            if (userName == null || userName.isBlank()) continue;

            // Buscar participación por userName (jugador registrado o invitado)
            ParticipationPlayer p = participaciones.stream()
                    .filter(part -> {
                        // Caso 1: Jugador registrado
                        if (part.getJugador() != null && userName.equalsIgnoreCase(part.getJugador().getUserName())) {
                            return true;
                        }
                        // Caso 2: Invitado (por su apodo)
                        if (part.isEsInvitado() && userName.equalsIgnoreCase(part.getInvitadoUsername())) {
                            return true;
                        }
                        return false;
                    })
                    .findFirst()
                    .orElse(null);

            if (p == null) {
                log.warn("Participación no encontrada para el jugador/invitado '{}' en el encuentro {}. Se omite.", userName, encuentroId);
                continue;
            }

            // Calcular diferencias
            int prevGoles = p.getGolesMarcados() == null ? 0 : p.getGolesMarcados();
            int prevAsis = p.getAsistencias() == null ? 0 : p.getAsistencias();
            int newGoles = stat.getGoles() == null ? 0 : stat.getGoles();
            int newAsis = stat.getAsistencias() == null ? 0 : stat.getAsistencias();

            int deltaGoles = newGoles - prevGoles;
            int deltaAsis = newAsis - prevAsis;

            // Guardar en participación (siempre, tanto para registrados como invitados)
            p.setGolesMarcados(newGoles);
            p.setAsistencias(newAsis);
            participationRepo.save(p);

            // Solo si es jugador registrado, actualizar PlayerStats
            if (p.getJugador() != null) {
                statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(gs -> {
                    gs.setTotalGoles(gs.getTotalGoles() + deltaGoles);
                    gs.setTotalAsistencias(gs.getTotalAsistencias() + deltaAsis);
                    statsRepo.save(gs);
                });
            } else {
                // Es invitado: solo registramos en log (opcional)
                log.debug("Estadísticas de invitado actualizadas: {} (goles: {}, asistencias: {})",
                        userName, newGoles, newAsis);
            }
        }
    }

    private void actualizarStatsResultadoJugadores(Match match) {
        if (match.getEquipoA() != null) {
            aplicarResultadoEquipo(match.getEquipoA());
        }
        if (match.getEquipoB() != null) {
            aplicarResultadoEquipo(match.getEquipoB());
        }
    }

    private void aplicarResultadoEquipo(Team team) {
        ResultadoEquipo resultado = team.getResultado();
        if (resultado == null) return;

        for (ParticipationPlayer p : team.getParticipaciones()) {
            if (!p.isAsistenciaConfirmada()) continue;
            if (p.getJugador() == null) continue;   // ← SALTA INVITADOS

            statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(stats -> {
                if (resultado == ResultadoEquipo.GANO) {
                    stats.setPartidosGanados(stats.getPartidosGanados() + 1);
                } else if (resultado == ResultadoEquipo.EMPATE) {
                    stats.setPartidosEmpatados(stats.getPartidosEmpatados() + 1);
                }
                statsRepo.save(stats);
            });
        }
    }

    // ----------------------------------------------------------------------
    // Obtener jugadores para registro (por encuentro)
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<JugadorParaRegistroDTO> obtenerJugadoresParaRegistro(Long encuentroId) {
        verificarAccesoAEncuentro(encuentroId);
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .map(p -> {
                    JugadorParaRegistroDTO dto = new JugadorParaRegistroDTO();

                    // Datos del jugador (registrado o invitado)
                    if (p.getJugador() != null) {
                        // Jugador registrado
                        dto.setUserName(p.getJugador().getUserName());
                        dto.setNombreCompleto(p.getJugador().getName() + " " + p.getJugador().getLastName());
                        dto.setPosicionDeJuego(p.getJugador().getPlayingPosition());
                    } else {
                        // Invitado
                        dto.setUserName(p.getInvitadoUsername());
                        dto.setNombreCompleto(p.getInvitadoNombre() + " " + p.getInvitadoApellido());
                        dto.setPosicionDeJuego(p.getPosicionDeJuego()); // la posición que eligió en el partido
                    }

                    // Datos del equipo
                    dto.setEquipoId(p.getEquipo() != null ? p.getEquipo().getId() : null);
                    dto.setEquipoNombre(p.getEquipo() != null ? p.getEquipo().getNombre() : null);

                    // Estadísticas actuales (si ya tienen)
                    dto.setGoles(p.getGolesMarcados() != null ? p.getGolesMarcados() : 0);
                    dto.setAsistencias(p.getAsistencias() != null ? p.getAsistencias() : 0);

                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Match> obtenerPorId(Long matchId) {
        verificarAccesoAEncuentro(matchId);
        return matchRepo.findById(matchId);
    }

    @Override
    @Transactional(readOnly = true)
    public MatchDetalleDTO obtenerDetalleDelEncuentro(Long id) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes acceso a este encuentro");
        }

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();
        return matchMapper.toDetalleDTO(match, jugadoresDTO);
    }

    // ----------------------------------------------------------------------
    // Listados generales (siempre filtrados por liga activa)
    // ----------------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<Match> listarTodosLosEncuentros() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return matchRepo.findByLeagueId(leagueId);
    }

    // ----------------------------------------------------------------------
    // Eliminar encuentro (cancelar) con notificación
    // ----------------------------------------------------------------------


    @Override
    @Transactional
    public Match guardarEncuentro(Match match) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para guardar este encuentro.");
        }
        if (match.getEstado() == null) {
            match.setEstado(EstadoEncuentro.ACTUAL);
        }
        if (match.getGolesEquipoA() == null) match.setGolesEquipoA(0);
        if (match.getGolesEquipoB() == null) match.setGolesEquipoB(0);
        return matchRepo.save(match);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamDTO> obtenerEquiposDelEncuentroActualConJugadores() {
        SeeCurrentMeetingDTO encuentroActual = verEncuentroActual();
        return encuentroActual.getEquipos();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechas(LocalDate desde, LocalDate hasta) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<Match> matches = matchRepo.findMatchesInWeek(desde, hasta, leagueId);

        return matches.stream().map(match -> {
            MatchResumenDTO dto = new MatchResumenDTO();
            dto.setId(match.getId());
            dto.setFecha(match.getFecha());
            dto.setJornada(match.getJornada());
            dto.setEstado(match.getEstado());
            dto.setJugadoresConfirmados(Optional.ofNullable(match.getCantidadJugadoresConfirmados()).orElse(0));
            dto.setGolesEquipoA(Optional.ofNullable(match.getGolesEquipoA()).orElse(0));
            dto.setGolesEquipoB(Optional.ofNullable(match.getGolesEquipoB()).orElse(0));
            dto.setEstadisticas(calcularEstadisticas(match.getId()));

            if (match.getEquipoA() != null) {
                dto.setEquipoA(teamMapper.toDTO(match.getEquipoA()));
            } else {
                TeamDTO placeholderA = new TeamDTO();
                placeholderA.setNombre("Equipo A");
                dto.setEquipoA(placeholderA);
            }
            if (match.getEquipoB() != null) {
                dto.setEquipoB(teamMapper.toDTO(match.getEquipoB()));
            } else {
                TeamDTO placeholderB = new TeamDTO();
                placeholderB.setNombre("Equipo B");
                dto.setEquipoB(placeholderB);
            }
            dto.setObservaciones(Optional.ofNullable(match.getObservaciones()).orElse(""));
            return dto;
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechasConParticipaciones(LocalDate desde, LocalDate hasta) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<Match> matches = matchRepo.findBetweenDatesWithParticipations(desde, hasta, leagueId);

        return matches.stream().map(match -> {
            List<ParticipationPlayer> parts = Optional.ofNullable(match.getParticipaciones())
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(p -> !p.isCancelada())
                    .collect(Collectors.toList());

            int confirmados = (int) parts.stream().filter(ParticipationPlayer::isAsistenciaConfirmada).count();
            MatchResumenDTO dto = matchMapper.toResumenDTO(match, confirmados);
            dto.setEstadisticas(calcularStatsDesdeParticipaciones(parts));
            return dto;
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MatchStatsDTO calcularEstadisticas(Long matchId) {
        verificarAccesoAEncuentro(matchId);
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        int totalGoles = participaciones.stream()
                .mapToInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .sum();
        int totalAsistencias = participaciones.stream()
                .mapToInt(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                .sum();

        List<ParticipationPlayerDTO> dtoList = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        Map<String, String> usernameToNombre = dtoList.stream()
                .filter(d -> d.getUserName() != null)
                .collect(Collectors.toMap(
                        ParticipationPlayerDTO::getUserName,
                        d -> Optional.ofNullable(d.getNombreJugador()).filter(s -> !s.isBlank()).orElse(d.getUserName()),
                        (a, b) -> a
                ));

        Map<String, Integer> golesPorJugador = participaciones.stream()
                .filter(p -> p.getJugador() != null && p.getJugador().getUserName() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getJugador().getUserName(),
                        Collectors.summingInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                ));

        Optional<Map.Entry<String, Integer>> goleadorOpt = golesPorJugador.entrySet().stream()
                .max(Map.Entry.comparingByValue());

        String goleadorUser = null;
        String goleadorNombre = null;
        int goleadorGoles = 0;
        if (goleadorOpt.isPresent() && goleadorOpt.get().getValue() > 0) {
            goleadorUser = goleadorOpt.get().getKey();
            goleadorGoles = goleadorOpt.get().getValue();
            goleadorNombre = usernameToNombre.getOrDefault(goleadorUser, goleadorUser);
        }

        Map<String, Integer> asistPorJugador = participaciones.stream()
                .filter(p -> p.getJugador() != null && p.getJugador().getUserName() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getJugador().getUserName(),
                        Collectors.summingInt(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                ));

        Optional<Map.Entry<String, Integer>> asistidorOpt = asistPorJugador.entrySet().stream()
                .max(Map.Entry.comparingByValue());

        String asistidorUser = null;
        String asistidorNombre = null;
        int asistidorAsistencias = 0;
        if (asistidorOpt.isPresent() && asistidorOpt.get().getValue() > 0) {
            asistidorUser = asistidorOpt.get().getKey();
            asistidorAsistencias = asistidorOpt.get().getValue();
            asistidorNombre = usernameToNombre.getOrDefault(asistidorUser, asistidorUser);
        }

        return MatchStatsDTO.builder()
                .totalGoles(totalGoles)
                .totalAsistencias(totalAsistencias)
                .goleadorUser(goleadorUser)
                .goleadorNombre(goleadorNombre)
                .goleadorGoles(goleadorGoles)
                .asistidorUser(asistidorUser)
                .asistidorNombre(asistidorNombre)
                .asistidorAsistencias(asistidorAsistencias)
                .build();
    }

    // ----------------------------------------------------------------------
    // Método auxiliar para verificar acceso a un encuentro (pertenencia a liga activa)
    // ----------------------------------------------------------------------
    private void verificarAccesoAEncuentro(Long matchId) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes acceso a este encuentro.");
        }
    }

    // ----------------------------------------------------------------------
    // Método auxiliar para calcular estadísticas desde lista de participaciones
    // ----------------------------------------------------------------------
    private MatchStatsDTO calcularStatsDesdeParticipaciones(List<ParticipationPlayer> parts) {
        if (parts == null || parts.isEmpty()) {
            return MatchStatsDTO.builder().totalGoles(0).totalAsistencias(0).build();
        }

        int totalGoles = parts.stream()
                .mapToInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .sum();
        int totalAsist = parts.stream()
                .mapToInt(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                .sum();

        // 🔥 NUEVO: Agrupa goles por usuario (registrado o invitado)
        Map<String, Integer> golesPorUser = parts.stream()
                .filter(p -> {
                    Integer goles = p.getGolesMarcados();
                    return goles != null && goles > 0;
                })
                .filter(p -> {
                    // Solo incluir si tiene un identificador válido
                    if (p.getJugador() != null && p.getJugador().getUserName() != null) return true;
                    return p.isEsInvitado() && p.getInvitadoUsername() != null;
                })
                .collect(Collectors.groupingBy(
                        p -> {
                            if (p.getJugador() != null) {
                                return p.getJugador().getUserName();
                            } else {
                                return p.getInvitadoUsername();
                            }
                        },
                        Collectors.summingInt(p -> p.getGolesMarcados() == null ? 0 : p.getGolesMarcados())
                ));

        Optional<Map.Entry<String, Integer>> goleadorOpt = golesPorUser.entrySet().stream()
                .max(Map.Entry.comparingByValue());

        String goleadorUser = null;
        String goleadorNombre = null;
        int goleadorGoles = 0;
        if (goleadorOpt.isPresent() && goleadorOpt.get().getValue() > 0) {
            final String goleadorKey = goleadorOpt.get().getKey();
            goleadorGoles = goleadorOpt.get().getValue();
            goleadorUser = goleadorKey;

            // Buscar nombre asociado (jugador o invitado)
            goleadorNombre = parts.stream()
                    .filter(p -> {
                        if (p.getJugador() != null && goleadorKey.equals(p.getJugador().getUserName())) return true;
                        return p.isEsInvitado() && goleadorKey.equals(p.getInvitadoUsername());
                    })
                    .map(p -> {
                        if (p.getJugador() != null) {
                            return Optional.ofNullable(p.getJugador().getUserName()).filter(s -> !s.isBlank()).orElse(goleadorKey);
                        } else {
                            return Optional.ofNullable(p.getInvitadoUsername()).filter(s -> !s.isBlank()).orElse(goleadorKey);
                        }
                    })
                    .findFirst()
                    .orElse(goleadorKey);
        }

        // 🔥 NUEVO: Agrupa asistencias por usuario (registrado o invitado)
        Map<String, Integer> asistPorUser = parts.stream()
                .filter(p -> {
                    Integer asis = p.getAsistencias();
                    return asis != null && asis > 0;
                })
                .filter(p -> {
                    if (p.getJugador() != null && p.getJugador().getUserName() != null) return true;
                    return p.isEsInvitado() && p.getInvitadoUsername() != null;
                })
                .collect(Collectors.groupingBy(
                        p -> {
                            if (p.getJugador() != null) {
                                return p.getJugador().getUserName();
                            } else {
                                return p.getInvitadoUsername();
                            }
                        },
                        Collectors.summingInt(p -> p.getAsistencias() == null ? 0 : p.getAsistencias())
                ));

        Optional<Map.Entry<String, Integer>> asistidorOpt = asistPorUser.entrySet().stream()
                .max(Map.Entry.comparingByValue());

        String asistidorUser = null;
        String asistidorNombre = null;
        int asistidorAsistencias = 0;
        if (asistidorOpt.isPresent() && asistidorOpt.get().getValue() > 0) {
            final String asistidorKey = asistidorOpt.get().getKey();
            asistidorAsistencias = asistidorOpt.get().getValue();
            asistidorUser = asistidorKey;

            asistidorNombre = parts.stream()
                    .filter(p -> {
                        if (p.getJugador() != null && asistidorKey.equals(p.getJugador().getUserName())) return true;
                        return p.isEsInvitado() && asistidorKey.equals(p.getInvitadoUsername());
                    })
                    .map(p -> {
                        if (p.getJugador() != null) {
                            return Optional.ofNullable(p.getJugador().getUserName()).filter(s -> !s.isBlank()).orElse(asistidorKey);
                        } else {
                            return Optional.ofNullable(p.getInvitadoUsername()).filter(s -> !s.isBlank()).orElse(asistidorKey);
                        }
                    })
                    .findFirst()
                    .orElse(asistidorKey);
        }

        return MatchStatsDTO.builder()
                .totalGoles(totalGoles)
                .totalAsistencias(totalAsist)
                .goleadorUser(goleadorUser)
                .goleadorNombre(goleadorNombre)
                .goleadorGoles(goleadorGoles)
                .asistidorUser(asistidorUser)
                .asistidorNombre(asistidorNombre)
                .asistidorAsistencias(asistidorAsistencias)
                .build();
    }

    @Override
    public LeagueMatchesInfoDTO getMatchesInfoForCurrentLeague() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        MatchQuotaInfo quota = subscriptionService.getMatchQuotaInfo(leagueId);
        List<Match> matches = matchRepo.findByLeagueIdOrderByFechaDesc(leagueId);
        List<MatchResumenDTO> matchDTOs = matches.stream()
                .map(match -> {
                    int confirmados = (int) participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                            .stream()
                            .filter(ParticipationPlayer::isAsistenciaConfirmada)
                            .count();
                    return matchMapper.toResumenDTO(match, confirmados);
                })
                .toList();
        return new LeagueMatchesInfoDTO(quota, matchDTOs);
    }

    // ----------------------------------------------------------------------
    // Cambiar estado a ACTUAL (inicio del partido) con notificación
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public void cambiarEstadoActual(Long partidoId) {
        Match partido = matchRepo.findById(partidoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado"));

        Long leagueId = partido.getLeagueId();

        // Validaciones sobre el partido que se intenta cambiar
        if (partido.getEstado() == EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido ya está en estado ACTUAL");
        }
        if (partido.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reactivar un partido FINALIZADO");
        }
        if (partido.getEstado() == EstadoEncuentro.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reactivar un partido CANCELADO");
        }

        // Verificar si ya existe un partido ACTUAL en la misma liga
        Optional<Match> actualExistente = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
        if (actualExistente.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un encuentro en estado ACTUAL. Debes finalizarlo o cancelarlo antes de cambiar otro a ACTUAL.");
        }

        // Si todo está bien, cambiar el estado
        partido.setEstado(EstadoEncuentro.ACTUAL);
        matchRepo.save(partido);

        // Notificaciones (se mantienen igual)
        List<Player> destinatarios = obtenerJugadoresConfirmados(partido.getId());
        List<DatosNotificacionJugador> destinatariosDTO = convertirJugadoresADTO(destinatarios);
        notificacionService.enviarInicioEncuentro(partido, destinatariosDTO);
    }

    // ==================== NUEVOS MÉTODOS AUXILIARES PARA NOTIFICACIONES ====================

    /**
     * Obtiene los jugadores que tienen asistencia confirmada en un encuentro.
     */
    private List<Player> obtenerJugadoresConfirmados(Long encuentroId) {
        if (encuentroId == null) return Collections.emptyList();
        return participationRepo.findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(encuentroId)
                .stream()
                .map(ParticipationPlayer::getJugador)
                .filter(Objects::nonNull)   // ← FILTRO CLAVE
                .collect(Collectors.toList());
    }

    /**
     * Clona un Match para comparar antes/después (solo campos relevantes).
     */
    private Match clonarMatchParaComparacion(Match original) {
        Match copia = new Match();
        copia.setFecha(original.getFecha());
        copia.setJornada(original.getJornada());
        copia.setHoraInicio(original.getHoraInicio());
        copia.setUbicacion(original.getUbicacion());
        copia.setTipoDeCancha(original.getTipoDeCancha());
        copia.setDuracion(original.getDuracion());
        copia.setObservaciones(original.getObservaciones());
        // Si necesitas más campos, agrégalos aquí
        return copia;
    }

    /**
     * Construye un texto legible con los cambios detectados entre dos versiones de un partido.
     */
    private String construirMensajeCambios(Match antes, Match despues) {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        if (!antes.getFecha().equals(despues.getFecha())) {
            sb.append("📅 Fecha: ").append(antes.getFecha().format(dateFormatter))
                    .append(" → ").append(despues.getFecha().format(dateFormatter)).append("<br>");
        }
        if (!antes.getJornada().equals(despues.getJornada())) {
            sb.append("📌 Jornada: ").append(antes.getJornada())
                    .append(" → ").append(despues.getJornada()).append("<br>");
        }
        if (!antes.getHoraInicio().equals(despues.getHoraInicio())) {
            sb.append("⏰ Hora: ").append(antes.getHoraInicio().format(timeFormatter))
                    .append(" → ").append(despues.getHoraInicio().format(timeFormatter)).append("<br>");
        }
        if (!antes.getUbicacion().equals(despues.getUbicacion())) {
            sb.append("📍 Ubicación: ").append(antes.getUbicacion())
                    .append(" → ").append(despues.getUbicacion()).append("<br>");
        }
        if (!antes.getTipoDeCancha().equals(despues.getTipoDeCancha())) {
            sb.append("🏟️ Tipo de cancha: ").append(antes.getTipoDeCancha())
                    .append(" → ").append(despues.getTipoDeCancha()).append("<br>");
        }
        if (antes.getDuracion() != despues.getDuracion()) {
            sb.append("⏱️ Duración: ").append(antes.getDuracion())
                    .append(" → ").append(despues.getDuracion()).append(" minutos<br>");
        }
        if (!Objects.equals(antes.getObservaciones(), despues.getObservaciones())) {
            sb.append("📝 Observaciones: ").append(antes.getObservaciones())
                    .append(" → ").append(despues.getObservaciones()).append("<br>");
        }
        if (sb.length() == 0) {
            return "No se detectaron cambios significativos.";
        }
        return sb.toString();
    }

    @Override
    public LeagueMatchesInfoDTO getMatchesInfoForLeague(Long leagueId) {
        // Obtener información de cuota de partidos de la suscripción de la liga
        MatchQuotaInfo quota = subscriptionService.getMatchQuotaInfo(leagueId);

        // Obtener todos los partidos de la liga ordenados por fecha descendente
        List<Match> matches = matchRepo.findByLeagueIdOrderByFechaDesc(leagueId);

        // Convertir a DTOs con el número de confirmados
        List<MatchResumenDTO> matchDTOs = matches.stream()
                .map(match -> {
                    int confirmados = (int) participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                            .stream()
                            .filter(ParticipationPlayer::isAsistenciaConfirmada)
                            .count();
                    return matchMapper.toResumenDTO(match, confirmados);
                })
                .toList();

        return new LeagueMatchesInfoDTO(quota, matchDTOs);
    }

    @Override
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechasConParticipaciones(LocalDate desde, LocalDate hasta, Long leagueId) {
        List<Match> matches = matchRepo.findBetweenDatesWithParticipations(desde, hasta, leagueId);
        return matches.stream().map(match -> {
            List<ParticipationPlayer> parts = Optional.ofNullable(match.getParticipaciones())
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(p -> !p.isCancelada())
                    .collect(Collectors.toList());
            int confirmados = (int) parts.stream().filter(ParticipationPlayer::isAsistenciaConfirmada).count();
            MatchResumenDTO dto = matchMapper.toResumenDTO(match, confirmados);
            dto.setEstadisticas(calcularStatsDesdeParticipaciones(parts));
            return dto;
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MatchDetalleDTO obtenerDetalleDelEncuentro(Long matchId, Long leagueId) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El partido no pertenece a esta liga");
        }
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();
        return matchMapper.toDetalleDTO(match, jugadoresDTO);
    }

    @Override
    public List<TeamDTO> obtenerEquiposDelEncuentroActualConJugadores(Long leagueId) {
        SeeCurrentMeetingDTO encuentroActual = verEncuentroActualPorLiga(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay encuentro activo en esta liga"));
        return encuentroActual.getEquipos();
    }

    @Override
    public Optional<Long> findLeagueIdByMatchId(Long matchId) {
        return matchRepo.findById(matchId).map(Match::getLeagueId);
    }

    // Método convertirJugadoresADTO (opcional, pero por seguridad)
    private List<DatosNotificacionJugador> convertirJugadoresADTO(List<Player> jugadores) {
        if (jugadores == null || jugadores.isEmpty()) {
            return Collections.emptyList();
        }
        return jugadores.stream()
                .filter(Objects::nonNull)   // ← PROTECCIÓN ADICIONAL
                .map(player -> {
                    PersonalData personal = player.getPersonalData();
                    return new DatosNotificacionJugador(
                            personal != null ? personal.getEmail() : null,
                            player.getName() + " " + player.getLastName(),
                            player.getUserName()
                    );
                })
                .filter(dto -> dto.getEmail() != null && !dto.getEmail().isBlank())
                .collect(Collectors.toList());
    }

    @Override
    public CurrentMatchStatusDTO getCurrentMatchStatus(Long leagueId) {
        // Buscar ACTUAL
        Optional<Match> actualOpt = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
        if (actualOpt.isPresent()) {
            Match m = actualOpt.get();
            return new CurrentMatchStatusDTO(true, m.getEstado(), m.getId(),
                    "Partido activo. Puedes confirmar tu asistencia.");
        }

        // Buscar el PENDIENTE más próximo
        Optional<Match> pendienteOpt = matchRepo.findTopByEstadoAndLeagueIdOrderByFechaAsc(EstadoEncuentro.PENDIENTE, leagueId);
        if (pendienteOpt.isPresent()) {
            Match m = pendienteOpt.get();
            return new CurrentMatchStatusDTO(false, m.getEstado(), m.getId(),
                    "El partido está pendiente de activación. Podrás confirmar cuando el administrador lo active.");
        }

        // No hay partido
        return new CurrentMatchStatusDTO(false, null, null,
                "No hay ningún partido programado en este momento.");
    }

    @Override
    public List<MatchResumenDTO> getLastNMatches(Long leagueId, int n) {
        // Obtener los últimos N partidos ordenados por fecha descendente
        List<Match> matches = matchRepo.findTopNByLeagueIdOrderByFechaDesc(leagueId, n);
        return matches.stream()
                .map(match -> {
                    int confirmados = (int) participationRepo.countByEncuentroIdAndAsistenciaConfirmadaTrue(match.getId());
                    return matchMapper.toResumenDTO(match, confirmados);
                })
                .collect(Collectors.toList());
    }

}