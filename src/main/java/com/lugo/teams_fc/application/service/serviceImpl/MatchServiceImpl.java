package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.mapper.*;

import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final TeamRepository teamRepo;
    private final PlayerStatsRepository statsRepo;
    private final TeamMapper teamMapper;
    private final MatchMapper matchMapper;
    private final ActiveLeagueService activeLeagueService;
    private final SubscriptionService subscriptionService; // <-- Inyectar SubscriptionService para verificar suscripciones
    private final PlanLimitsService planLimitsService; // <-- Inyectar PlanLimitsService para verificar límites de plan

    public MatchServiceImpl(
            MatchRepository matchRepo,
            ParticipationPlayerRepository participationRepo,
            TeamRepository teamRepo,
            PlayerStatsRepository statsRepo,
            TeamMapper teamMapper,
            MatchMapper matchMapper,
            ActiveLeagueService activeLeagueService, SubscriptionService subscriptionService, PlanLimitsService planLimitsService
    ) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
        this.activeLeagueService = activeLeagueService;
        this.subscriptionService = subscriptionService;
        this.planLimitsService = planLimitsService;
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
        if (ligaId == null) {
            System.out.println("❌ verEncuentroActualPorLiga: ligaId es null");
            return Optional.empty();
        }

        System.out.println("🔍 verEncuentroActualPorLiga: Buscando encuentro ACTUAL para ligaId = " + ligaId);

        // Buscar el encuentro actual en la liga especificada
        Optional<Match> matchOpt = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, ligaId);

        if (matchOpt.isEmpty()) {
            System.out.println("❌ verEncuentroActualPorLiga: No se encontró encuentro ACTUAL para ligaId = " + ligaId);
            return Optional.empty();
        }

        Match match = matchOpt.get();
        System.out.println("✅ verEncuentroActualPorLiga: Encuentro encontrado ID = " + match.getId());
        System.out.println("   fotoCancha = " + match.getFotoCancha());

        try {
            // Obtener participaciones confirmadas del encuentro
            List<ParticipationPlayer> confirmados = participationRepo
                    .findByEncuentroIdAndCanceladaFalse(match.getId())
                    .stream()
                    .filter(ParticipationPlayer::isAsistenciaConfirmada)
                    .toList();
            System.out.println("   Participaciones confirmadas: " + confirmados.size());

            // Agrupar jugadores por equipo
            Map<Long, List<ParticipationPlayerDTO>> jugadoresPorEquipo = confirmados.stream()
                    .collect(Collectors.groupingBy(
                            pp -> pp.getEquipo() != null ? pp.getEquipo().getId() : -1L,
                            Collectors.mapping(ParticipationPlayerMapper::toDTO, Collectors.toList())
                    ));

            // Construir lista de equipos con sus jugadores
            List<TeamDTO> equipos = new ArrayList<>();
            if (match.getEquipoA() != null) {
                TeamDTO equipoA = teamMapper.toDTO(
                        match.getEquipoA(),
                        jugadoresPorEquipo.getOrDefault(match.getEquipoA().getId(), List.of())
                );
                equipos.add(equipoA);
                System.out.println("   Equipo A ID: " + match.getEquipoA().getId() + ", jugadores: " + equipoA.getJugadores().size());
            }
            if (match.getEquipoB() != null) {
                TeamDTO equipoB = teamMapper.toDTO(
                        match.getEquipoB(),
                        jugadoresPorEquipo.getOrDefault(match.getEquipoB().getId(), List.of())
                );
                equipos.add(equipoB);
                System.out.println("   Equipo B ID: " + match.getEquipoB().getId() + ", jugadores: " + equipoB.getJugadores().size());
            }

            // Construir y retornar el DTO
            SeeCurrentMeetingDTO dto = SeeCurrentMeetingDTO.builder()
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

            System.out.println("✅ verEncuentroActualPorLiga: DTO construido exitosamente para encuentro ID = " + match.getId());
            return Optional.of(dto);

        } catch (Exception e) {
            System.err.println("❌ verEncuentroActualPorLiga: Error al construir el DTO para encuentro ID = " + match.getId());
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Optional<Match> verEncuentroSegunCrud() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
    }

    // ----------------------------------------------------------------------
    // Listar confirmados del encuentro actual
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual() {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Optional<Match> matchOpt = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);
        if (matchOpt.isEmpty()) {
            return Collections.emptyList(); // ← retorna lista vacía, no lanza excepción
        }
        Match match = matchOpt.get();
        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();
        return confirmados.stream().map(JugadorParaRegistroMapper::toDto).toList();
    }

    // ----------------------------------------------------------------------
// Crear encuentro
// ----------------------------------------------------------------------
    @Override
    @Transactional
    public Match crearEncuentro(MatchDTO dto) {
        Player currentPlayer = activeLeagueService.getCurrentPlayer();
        Long leagueId = activeLeagueService.getCurrentLeagueId();

        // ========== VALIDACIÓN DE LÍMITES DE SUSCRIPCIÓN ==========
        MatchQuotaInfo quota = subscriptionService.getMatchQuotaInfo(leagueId, dto.getFecha());
        if (quota.getRemainingMatches() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    String.format("Límite de partidos mensuales alcanzado. Has usado %d de %d partidos este mes.",
                            quota.getUsedMatches(), quota.getMaxMatchesPerMonth()));
        }
        // ===========================================================

        // Validar que la fecha no sea anterior a hoy
        if (dto.getFecha().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes crear partidos en fechas pasadas.");
        }

        // Validar y obtener el formato del partido
        MatchFormat format = dto.getMatchFormat();
        if (format == null) {
            format = MatchFormat.F11V11; // valor por defecto
        }

        // Crear entidad base (sin estado)
        Match nuevo = crearEntidadMatchBase(dto);
        nuevo.setLeagueId(leagueId);
        nuevo.setCreatedBy(currentPlayer);
        nuevo.setEstado(EstadoEncuentro.PENDIENTE);
        nuevo.setMatchFormat(format); // <-- asignar formato
        nuevo = matchRepo.save(nuevo);

        // Preparar nombres/observaciones
        String nombreA = dto.getEquipoA() != null ? dto.getEquipoA().getNombre() : "Equipo A";
        String obsA = dto.getEquipoA() != null ? dto.getEquipoA().getObservacionesTeam() : "";
        String nombreB = dto.getEquipoB() != null ? dto.getEquipoB().getNombre() : "Equipo B";
        String obsB = dto.getEquipoB() != null ? dto.getEquipoB().getObservacionesTeam() : "";

        // Crear y guardar equipos
        Team equipoA = crearEquipo(nombreA, obsA, nuevo);
        Team equipoB = crearEquipo(nombreB, obsB, nuevo);
        equipoA.setLeagueId(leagueId);
        equipoB.setLeagueId(leagueId);
        equipoA = teamRepo.save(equipoA);
        equipoB = teamRepo.save(equipoB);

        nuevo.setEquipoA(equipoA);
        nuevo.setEquipoB(equipoB);

        return matchRepo.save(nuevo);
    }
    // Métodos privados auxiliares (sin cambios)
    private Match crearEntidadMatchBase(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setHoraInicio(dto.getHoraInicio());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        // El estado se asigna en el método crear (o actualizar)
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
// Actualizar encuentro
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
        if (existente.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "⚠️ Solo se puede editar el encuentro actual.");
        }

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

        // Actualizar formato si se proporciona (opcional)
        if (dto.getMatchFormat() != null) {
            existente.setMatchFormat(dto.getMatchFormat());
        }

        // Actualizar nombres de equipos si vienen en el DTO
        if (existente.getEquipoA() != null && dto.getEquipoA() != null) {
            existente.getEquipoA().setNombre(dto.getEquipoA().getNombre());
            existente.getEquipoA().setObservacionesTeam(dto.getEquipoA().getObservacionesTeam());
        }
        if (existente.getEquipoB() != null && dto.getEquipoB() != null) {
            existente.getEquipoB().setNombre(dto.getEquipoB().getNombre());
            existente.getEquipoB().setObservacionesTeam(dto.getEquipoB().getObservacionesTeam());
        }

        // Guardar cambios (cascade puede persistir equipos si es necesario)
        return matchRepo.save(existente);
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
                .map(ParticipationPlayer::getPosicionDeJuego)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO dto = matchMapper.toDetalleDTO(match, jugadoresDTO);
        dto.setCantidadPorPosicion(cantidadPorPosicion);
        return dto;
    }

    // ----------------------------------------------------------------------
    // Cerrar y registrar estadísticas (finalizar encuentro)
    // ----------------------------------------------------------------------
    @Override
    @Transactional
    public MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Encuentro no encontrado"));

        // Verificar pertenencia a la liga activa
        if (!match.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar este encuentro.");
        }

        if (match.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El encuentro ya fue cerrado");
        }

        // Actualizar participaciones y stats (goles, asistencias)
        actualizarParticipacionesYStats(encuentroId, cierreDto.getEstadisticas());

        // Recalcular goles por equipo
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

        // Definir resultado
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

        // Cerrar encuentro
        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        match.setObservaciones(cierreDto.getObservacionesGenerales());
        match.setEstado(EstadoEncuentro.FINALIZADO);
        matchRepo.save(match);

        // Actualizar equipos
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

        // Actualizar stats por resultado
        actualizarStatsResultadoJugadores(match);

        // Construir DTO respuesta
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

        // Actualizar participaciones y stats
        actualizarParticipacionesYStats(encuentroId, dto.getEstadisticas());

        // Recalcular goles por equipo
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

        // Persistir en match
        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        matchRepo.save(match);

        // Reflejar en equipos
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

        estadisticas.forEach(stat -> {
            ParticipationPlayer p = participationRepo
                    .findByEncuentroIdAndJugador_UserName(encuentroId, stat.getUserName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Participación no encontrada: " + stat.getUserName()));

            int prevGoles = p.getGolesMarcados() == null ? 0 : p.getGolesMarcados();
            int prevAsis = p.getAsistencias() == null ? 0 : p.getAsistencias();
            int newGoles = stat.getGoles() == null ? 0 : stat.getGoles();
            int newAsis = stat.getAsistencias() == null ? 0 : stat.getAsistencias();

            int deltaGoles = newGoles - prevGoles;
            int deltaAsis = newAsis - prevAsis;

            p.setGolesMarcados(newGoles);
            p.setAsistencias(newAsis);
            participationRepo.save(p);

            // Actualizar estadísticas globales (por liga, se ajustará después)
            statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(gs -> {
                gs.setTotalGoles(gs.getTotalGoles() + deltaGoles);
                gs.setTotalAsistencias(gs.getTotalAsistencias() + deltaAsis);
                statsRepo.save(gs);
            });
        });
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
                .map(JugadorParaRegistroMapper::toDto)
                .toList();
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
        match.setEstado(EstadoEncuentro.CANCELADO);
        matchRepo.save(match);
    }

    @Override
    @Transactional
    public Match guardarEncuentro(Match match) {
        // Este método probablemente no se usa, pero por si acaso verificamos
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

        Map<String, Integer> golesPorUser = parts.stream()
                .filter(p -> p.getGolesMarcados() != null && p.getGolesMarcados() > 0)
                .filter(p -> p.getJugador() != null && p.getJugador().getUserName() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getJugador().getUserName(),
                        Collectors.summingInt(ParticipationPlayer::getGolesMarcados)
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

            goleadorNombre = parts.stream()
                    .map(ParticipationPlayer::getJugador)
                    .filter(Objects::nonNull)
                    .filter(pl -> goleadorKey.equals(pl.getUserName()))
                    .map(pl -> Optional.ofNullable(pl.getUserName()).filter(s -> !s.isBlank()).orElse(pl.getUserName()))
                    .findFirst()
                    .orElse(goleadorKey);
        }

        Map<String, Integer> asistPorUser = parts.stream()
                .filter(p -> p.getAsistencias() != null && p.getAsistencias() > 0)
                .filter(p -> p.getJugador() != null && p.getJugador().getUserName() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getJugador().getUserName(),
                        Collectors.summingInt(ParticipationPlayer::getAsistencias)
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
                    .map(ParticipationPlayer::getJugador)
                    .filter(Objects::nonNull)
                    .filter(pl -> asistidorKey.equals(pl.getUserName()))
                    .map(pl -> Optional.ofNullable(pl.getUserName()).filter(s -> !s.isBlank()).orElse(pl.getUserName()))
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
    @Transactional(readOnly = true)
    public LeagueMatchesInfoDTO getMatchesInfoForCurrentLeague(LocalDate referenceDate) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        MatchQuotaInfo quota = subscriptionService.getMatchQuotaInfo(leagueId, referenceDate);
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

    @Override
    @Transactional
    public void cambiarEstadoActual(Long partidoId) {
        // 1. Obtener el partido a activar
        Match partido = matchRepo.findById(partidoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado"));

        Long leagueId = partido.getLeagueId();

        // 2. Verificar que el partido no esté ya ACTUAL o FINALIZADO/CANCELADO
        if (partido.getEstado() == EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido ya está en estado ACTUAL");
        }
        if (partido.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reactivar un partido FINALIZADO");
        }
        if (partido.getEstado() == EstadoEncuentro.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reactivar un partido CANCELADO");
        }

        // 3. Buscar si ya hay otro partido ACTUAL en la misma liga
        Optional<Match> actualExistente = matchRepo.findByEstadoAndLeagueId(EstadoEncuentro.ACTUAL, leagueId);

        // 4. Si existe, lo pasamos a PENDIENTE (o podemos lanzar error, según prefieras)
        actualExistente.ifPresent(m -> {
            m.setEstado(EstadoEncuentro.PENDIENTE);
            matchRepo.save(m);

        });

        // 5. Cambiar el estado del partido seleccionado a ACTUAL
        partido.setEstado(EstadoEncuentro.ACTUAL);
        matchRepo.save(partido);

    }
}