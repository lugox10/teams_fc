package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Primary
@Transactional(readOnly = true)  // Por defecto, todos los métodos son readOnly
public class ParticipationServiceImpl implements ParticipationService {

    private static final Logger log = LoggerFactory.getLogger(ParticipationServiceImpl.class);

    // ---- constantes reutilizables ----
    private static final Map<PlayingPosition, Integer> GLOBAL_MAX_BY_POSITION = Map.of(
            PlayingPosition.ARQUERO, 2,
            PlayingPosition.DEFENSA, 4,
            PlayingPosition.VOLANTE, 4,
            PlayingPosition.MEDIOCAMPISTA, 4,
            PlayingPosition.DELANTERO, 2,
            PlayingPosition.THE_BEST_PLAYER, 2
    );

    private static final Map<PlayingPosition, Integer> PER_TEAM_MAX_BY_POSITION = Map.of(
            PlayingPosition.ARQUERO, 1,
            PlayingPosition.DEFENSA, 2,
            PlayingPosition.MEDIOCAMPISTA, 2,
            PlayingPosition.VOLANTE, 2,
            PlayingPosition.DELANTERO, 1,
            PlayingPosition.THE_BEST_PLAYER, 1
    );

    private static final int MAX_TOTAL_PLAYERS = 18;
    private static final int MAX_PLAYERS_PER_TEAM = 9;

    // ---- repos y servicios ----
    private final PlayerRepository playerRepo;
    private final MatchService matchService;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsRepository statsRepo;
    private final TeamRepository teamRepo;

    public ParticipationServiceImpl(PlayerRepository playerRepo,
                                    MatchService matchService,
                                    ParticipationPlayerRepository participationRepo,
                                    PlayerStatsRepository statsRepo,
                                    TeamRepository teamRepo) {
        this.playerRepo = playerRepo;
        this.matchService = matchService;
        this.participationRepo = participationRepo;
        this.statsRepo = statsRepo;
        this.teamRepo = teamRepo;
    }

    // ------------------ Confirmaciones (USER) ------------------


    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        // Solo permitir confirmación si encuentro ACTUAL
        if (encuentro.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Mostro maneja la ansiedad, No se pueden confirmar participaciones en un encuentro que no está Creado.");
        }

        ParticipationPlayer participacion = obtenerOcrearParticipacion(jugador, encuentro);

        if (Boolean.TRUE.equals(participacion.isAsistenciaConfirmada()) && !participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya estás confirmado en este encuentro. No puedes reconfirmar ni cambiar tu posición.");
        }

        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya habías cancelado tu participación. No puedes volver a confirmarla. Ajusta bien tus tiempos crack 😉");
        }

        PlayingPosition posicion = validarYObtenerPosicion(dto.getPosicion());

        // 🔥 QUITAR EL TRY-CATCH - dejar que la excepción fluya naturalmente
        validarCuposDisponibles(encuentro, jugador, posicion);

        Team equipoAsignado = asignarEquipo(encuentro, jugador, posicion);

        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        participacion.setFueArquero(posicion == PlayingPosition.ARQUERO);
        participacion.setEquipo(equipoAsignado);

        ParticipationPlayer saved = participationRepo.save(participacion);

        actualizarEstadisticas(jugador, posicion);

        return ParticipationPlayerMapper.toDTO(saved);
    }

    @Override
    public ParticipationPlayerDTO adminConfirmarParticipacion(String userName, String posicion) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO();
        dto.setPosicion(posicion);
        return confirmarParticipacion(userName, dto);
    }

    // ------------------ Cancelaciones (USER / ADMIN) ------------------
    @Transactional
    public void cancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        // 🔒 VALIDACIÓN NUEVA: evitar NPE si el encuentro no tiene fecha/hora
        if (encuentro.getFecha() == null || encuentro.getHoraInicio() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "El encuentro activo no tiene fecha u hora definida. Contacta al administrador.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime fechaHoraEncuentro = LocalDateTime.of(encuentro.getFecha(), encuentro.getHoraInicio());

        if (ahora.isAfter(fechaHoraEncuentro.minusHours(2))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes cancelar tu asistencia faltando menos de 2 horas,Recuerda la amonestación por cancelación tardía es de 1 punto. Si tienes dudas sobre tu amonestación, revisa tu perfil o contacta al admin.");
        }

        ParticipationPlayer participacion = participationRepo
                .findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No estás registrado o ya cancelaste"));

        aplicarCancelacionYActualizarStats(participacion);
    }

    @Transactional
    public void adminCancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = participationRepo
                .findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No está registrado en el encuentro"));

        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La participación ya está cancelada");
        }

        aplicarCancelacionYActualizarStats(participacion);
    }

    // ------------------ Estado consolidado / consultas ------------------

    @Override
    @Transactional(readOnly = true)
    public ParticipationStatusDTO obtenerEstadoDetalladoParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Optional<Match> optEncuentro = matchService.verEncuentroSegunCrud();
        ParticipationPlayer participacion = null;
        Match encuentro = null;

        if (optEncuentro.isPresent()) {
            encuentro = optEncuentro.get();
            participacion = participationRepo.findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(jugador.getId(), encuentro.getId())
                    .orElse(null);
        } else {
            Optional<ParticipationPlayer> ultima = participationRepo.findTopByJugadorIdOrderByEncuentro_FechaDesc(jugador.getId());
            if (ultima.isPresent()) {
                participacion = ultima.get();
                encuentro = participacion.getEncuentro();
            }
        }

        if (encuentro == null && participacion == null) {
            return ParticipationStatusDTO.builder()
                    .confirmado(false)
                    .equipo(null)
                    .posicion(null)
                    .encuentroId(null)
                    .jornada(null)
                    .fecha(null)
                    .hora(null)
                    .pagoInmediato(false)
                    .pagaraDespues(false)
                    .confirmadoPorAdmin(false)
                    .cancelada(false)
                    .build();
        }

        Long encuentroId = (encuentro != null) ? encuentro.getId() : null;
        String jornada = (encuentro != null) ? encuentro.getJornada() : null;
        LocalDate fecha = (encuentro != null) ? encuentro.getFecha() : null;
        LocalTime hora = (encuentro != null) ? encuentro.getHoraInicio() : null;

        if (participacion == null) {
            return ParticipationStatusDTO.builder()
                    .confirmado(false)
                    .equipo(null)
                    .posicion(null)
                    .encuentroId(encuentroId)
                    .jornada(jornada)
                    .fecha(fecha)
                    .hora(hora)
                    .pagoInmediato(false)
                    .pagaraDespues(false)
                    .confirmadoPorAdmin(false)
                    .cancelada(false)
                    .build();
        }

        boolean confirmadoReal = Boolean.TRUE.equals(participacion.isAsistenciaConfirmada()) && !participacion.isCancelada();

        return ParticipationStatusDTO.builder()
                .confirmado(confirmadoReal)
                .equipo(participacion.getEquipo() != null ? participacion.getEquipo().getNombre() : null)
                .posicion(participacion.getPosicionDeJuego())
                .encuentroId(encuentroId)
                .jornada(jornada)
                .fecha(fecha)
                .hora(hora)
                .pagoInmediato(Boolean.TRUE.equals(participacion.isPagoInmediato()))
                .pagaraDespues(Boolean.TRUE.equals(participacion.isPagaraDespues()))
                .confirmadoPorAdmin(Boolean.TRUE.equals(participacion.isConfirmadoPorAdmin()))
                .cancelada(Boolean.TRUE.equals(participacion.isCancelada()))
                .build();
    }

    @Override
    public boolean hayEncuentroActivo() {
        return matchService.verEncuentroSegunCrud().isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParticipationPlayerDTO> obtenerParticipacionActualDTO(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Optional<Match> optEncuentro = matchService.verEncuentroSegunCrud();
        if (optEncuentro.isEmpty()) {
            log.warn("No hay encuentro actual definido");
            return Optional.empty();
        }

        Long encuentroId = optEncuentro.get().getId();

        Optional<ParticipationPlayer> optPart =
                participationRepo.findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(jugador.getId(), encuentroId);

        if (optPart.isEmpty()) {
            log.warn("No se encontró participación para jugadorId={} en encuentroId={}", jugador.getId(), encuentroId);
            return Optional.empty();
        }

        log.info("Participación encontrada -> participationId={}", optPart.get().getId());
        return optPart.map(ParticipationPlayerMapper::toDTO);
    }

    public List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual() {
        Match encuentro = validarEncuentroActivo();

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId());

        Map<PlayingPosition, Long> ocupadas = confirmados.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayer::getPosicionDeJuego,
                        Collectors.counting()
                ));

        List<PositionDisponibilidadDTO> resultado = new ArrayList<>();
        for (Map.Entry<PlayingPosition, Integer> entry : GLOBAL_MAX_BY_POSITION.entrySet()) {
            PlayingPosition pos = entry.getKey();
            int total = entry.getValue();
            int ocup = ocupadas.getOrDefault(pos, 0L).intValue();
            int disponibles = Math.max(0, total - ocup);
            resultado.add(new PositionDisponibilidadDTO(pos.name(), total, ocup, disponibles));
        }
        return resultado;
    }

    // ------------------ Lógica interna (cancelaciones / asignaciones / validaciones) ------------------

    private void aplicarCancelacionYActualizarStats(ParticipationPlayer participacion) {
        participacion.setCancelada(true);
        participationRepo.save(participacion);

        Player jugador = participacion.getJugador();
        if (jugador == null || jugador.getId() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Participación inválida: jugador no presente");
        }

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseGet(() -> {
                    PlayerStats nuevo = new PlayerStats();
                    nuevo.setJugador(jugador);
                    return nuevo;
                });

        stats.registrarCancelacionParticipacion(participacion.getPosicionDeJuego());

        List<ParticipationPlayer> participacionesActivas = participationRepo
                .findByJugadorIdAndCanceladaFalse(jugador.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());

        stats.actualizarPosicionMasFrecuente(participacionesActivas);
        statsRepo.save(stats);

        log.info("Cancelación aplicada: jugadorId={} participacionId={}, statsId={}",
                jugador.getId(), participacion.getId(), stats.getId());
    }

    private Player validarJugadorExistente(String userName) {
        return playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));
    }

    private Match validarEncuentroActivo() {
        return matchService.verEncuentroSegunCrud()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro programado"));
    }

    private ParticipationPlayer obtenerOcrearParticipacion(Player jugador, Match encuentro) {
        Optional<ParticipationPlayer> opt = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId());
        if (opt.isPresent()) {
            return opt.get();
        } else {
            ParticipationPlayer nueva = new ParticipationPlayer();
            nueva.setJugador(jugador);
            nueva.setEncuentro(encuentro);
            nueva.setGolesMarcados(0);
            nueva.setAsistencias(0);
            nueva.setAsistenciaConfirmada(false);
            nueva.setFueArquero(false);
            return nueva;
        }
    }

    private PlayingPosition validarYObtenerPosicion(String posicionStr) {
        try {
            return PlayingPosition.valueOf(posicionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Posición inválida: " + posicionStr);
        }
    }

    private void validarCuposDisponibles(Match encuentro, Player jugador, PlayingPosition posicion) {
        System.out.println("🔍 ENTRANDO A validarCuposDisponibles para: " + posicion);

        long totalConfirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();
        System.out.println("   totalConfirmados = " + totalConfirmados);

        // 1. ENCUENTRO COMPLETO
        if (totalConfirmados >= MAX_TOTAL_PLAYERS) {
            System.out.println("🔴 CASO 1: Encuentro completo");
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "⛔ El encuentro ya está completo (18 jugadores). No hay más cupos disponibles.");
        }

        int maxGlobalPos = GLOBAL_MAX_BY_POSITION.getOrDefault(posicion, 0);
        long ocupadosGlobalPos = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() == posicion)
                .count();
        System.out.println("   maxGlobalPos = " + maxGlobalPos);
        System.out.println("   ocupadosGlobalPos = " + ocupadosGlobalPos);

        // 2. POSICIÓN AGOTADA
        if (ocupadosGlobalPos >= maxGlobalPos) {
            System.out.println("🔴 CASO 2: Posición agotada - " + posicion);
            String mensaje = switch (posicion) {
                case DEFENSA -> "❌ La posición de DEFENSA ya está completa (4 jugadores).";
                case VOLANTE -> "❌ La posición de VOLANTE ya está completa (4 jugadores).";
                case MEDIOCAMPISTA -> "❌ La posición de MEDIOCAMPISTA ya está completa (4 jugadores).";
                case DELANTERO -> "❌ La posición de DELANTERO ya está completa (2 jugadores).";
                case THE_BEST_PLAYER -> "❌ La posición de THE BEST PLAYER ya está completa (2 jugadores).";
                case ARQUERO -> "❌ La posición de ARQUERO ya está completa (2 jugadores).";
            };
            throw new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
        }

        // 3. CASOS ARQUERO
        if (posicion == PlayingPosition.ARQUERO) {
            System.out.println("🔍 CASO ARQUERO - jugador.getPlayingPosition() = " + jugador.getPlayingPosition());

            if (jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
                System.out.println("🔴 CASO 3a: No arquero eligiendo ARQUERO");
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "⛔ Solo los jugadores registrados como ARQUERO pueden elegir esa posición.");
            }

            if (totalConfirmados < (MAX_TOTAL_PLAYERS - 2)) {
                System.out.println("🔴 CASO 3b: Arquero muy temprano");
                int faltan = (MAX_TOTAL_PLAYERS - 2) - (int) totalConfirmados;
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "⏳ Los arqueros son los últimos en confirmar. Faltan " + faltan + " jugadores.");
            }
            System.out.println("✅ CASO 3c: Arquero puede confirmar");
        }

        System.out.println("✅ VALIDACIÓN EXITOSA - Continuando con asignación de equipo");
    }

    private Team asignarEquipo(Match encuentro, Player jugador, PlayingPosition posicion) {
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();

        if (equipoA == null || equipoB == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Equipos no configurados en el encuentro");
        }

        List<ParticipationPlayer> confirmados = participationRepo
                .findByEncuentroIdAndCanceladaFalse(encuentro.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());

        long countA = confirmados.stream().filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoA.getId())).count();
        long countB = confirmados.stream().filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoB.getId())).count();

        if (countA >= MAX_PLAYERS_PER_TEAM && countB >= MAX_PLAYERS_PER_TEAM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ambos equipos ya están completos (" + MAX_PLAYERS_PER_TEAM + " jugadores cada uno).");
        }

        Map<PlayingPosition, Long> posCountA = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoA.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        Map<PlayingPosition, Long> posCountB = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoB.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        boolean equipoAValido = countA < MAX_PLAYERS_PER_TEAM && posCountA.getOrDefault(posicion, 0L) < PER_TEAM_MAX_BY_POSITION.getOrDefault(posicion, 0);
        boolean equipoBValido = countB < MAX_PLAYERS_PER_TEAM && posCountB.getOrDefault(posicion, 0L) < PER_TEAM_MAX_BY_POSITION.getOrDefault(posicion, 0);

        if (equipoAValido && equipoBValido) {
            return (countA <= countB) ? equipoA : equipoB;
        } else if (equipoAValido) {
            return equipoA;
        } else if (equipoBValido) {
            return equipoB;
        }

        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "No hay cupo para la posición " + posicion.name() + " en ninguno de los equipos.");
    }

    private void actualizarEstadisticas(Player jugador, PlayingPosition posicion) {
        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseGet(() -> {
                    PlayerStats nuevo = new PlayerStats();
                    nuevo.setJugador(jugador);
                    return nuevo;
                });

        if (posicion != null) {
            stats.registrarParticipacion(posicion);
        }

        List<ParticipationPlayer> historial = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());

        stats.actualizarPosicionMasFrecuente(historial);
        statsRepo.save(stats);
    }

    // ------------------ ADMIN: edición de equipos ------------------

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public TeamsAdminDTO obtenerEquiposPorEncuentro(Long encuentroId) {
        Match match = matchService.obtenerPorId(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        Long equipoAId = match.getEquipoA() != null ? match.getEquipoA().getId() : null;
        Long equipoBId = match.getEquipoB() != null ? match.getEquipoB().getId() : null;

        List<ParticipationPlayer> list = participationRepo.findByEncuentroId(encuentroId)
                .stream()
                .filter(p -> !Boolean.TRUE.equals(p.isCancelada())) // excluir cancelados
                .collect(Collectors.toList());

        List<ParticipationPlayerDTO> equipoA = list.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoAId))
                .map(ParticipationPlayerMapper::toDTO)
                .collect(Collectors.toList());

        List<ParticipationPlayerDTO> equipoB = list.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoBId))
                .map(ParticipationPlayerMapper::toDTO)
                .collect(Collectors.toList());

        return TeamsAdminDTO.builder().equipoA(equipoA).equipoB(equipoB).build();
    }


    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public TeamsAdminDTO obtenerEquiposDelEncuentroActual() {
        Match match = matchService.verEncuentroSegunCrud()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro activo"));
        return obtenerEquiposPorEncuentro(match.getId());
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ParticipationPlayerDTO cambiarEquipo(Long participationId, Long nuevoEquipoId) {
        ParticipationPlayer p = participationRepo.findById(participationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada: " + participationId));

        Match match = p.getEncuentro();
        if (match == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Participación sin encuentro asociado");

        verificarEncuentroEditable(match);

        Team nuevo = teamRepo.findById(nuevoEquipoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado: " + nuevoEquipoId));

        if (nuevo.getEncuentro() == null || !Objects.equals(nuevo.getEncuentro().getId(), match.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El equipo no pertenece al mismo encuentro");
        }

        p.setEquipo(nuevo);
        ParticipationPlayer saved = participationRepo.save(p);
        return ParticipationPlayerMapper.toDTO(saved);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ParticipationPlayerDTO cambiarPosicion(Long participationId, String nuevaPosicion) {
        ParticipationPlayer p = participationRepo.findById(participationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada: " + participationId));

        Match match = p.getEncuentro();
        if (match == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Participación sin encuentro asociado");

        verificarEncuentroEditable(match);

        try {
            PlayingPosition pos = PlayingPosition.valueOf(nuevaPosicion.toUpperCase());
            p.setPosicionDeJuego(pos);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Posición inválida: " + nuevaPosicion);
        }

        ParticipationPlayer saved = participationRepo.save(p);
        return ParticipationPlayerMapper.toDTO(saved);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void quitarJugador(Long participationId) {
        ParticipationPlayer p = participationRepo.findById(participationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada: " + participationId));

        Match match = p.getEncuentro();
        if (match == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Participación sin encuentro asociado");

        verificarEncuentroEditable(match);

        p.setCancelada(true);
        p.setAsistenciaConfirmada(false);
        participationRepo.save(p);
    }

    // ---- helpers admin / util ----
    private void verificarEncuentroEditable(Match match) {
        // editable solo si ACTUAL
        if (match.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No se puede editar: el encuentro no está en estado ACTUAL.");
        }
    }

    private boolean esEquipoA(Team t) {
        if (t == null) return false;
        try {
            if (t.getCodigo() != null) return "A".equalsIgnoreCase(t.getCodigo());
        } catch (Exception ignored) {}
        if (t.getNombre() != null) return t.getNombre().toUpperCase().contains("A");
        return false;
    }

    private boolean esEquipoB(Team t) {
        if (t == null) return false;
        try {
            if (t.getCodigo() != null) return "B".equalsIgnoreCase(t.getCodigo());
        } catch (Exception ignored) {}
        if (t.getNombre() != null) return t.getNombre().toUpperCase().contains("B");
        return false;
    }

    private String traduccionPosicion(PlayingPosition pos) {
        return switch (pos) {
            case ARQUERO -> "ARQUERO";
            case DEFENSA -> "DEFENSA";
            case VOLANTE -> "VOLANTE";
            case MEDIOCAMPISTA -> "MEDIOCAMPISTA";
            case DELANTERO -> "DELANTERO";
            case THE_BEST_PLAYER -> "THE BEST PLAYER (TBP)";
        };
    }

    @Override
    public List<ParticipationPlayerDTO> findDeudasPendientes(String username) {
        List<ParticipationPlayer> deudas = participationRepo.findDeudasPendientesByUsername(username);
        return deudas.stream().map(ParticipationPlayerMapper::toDTO).toList();
    }


}
