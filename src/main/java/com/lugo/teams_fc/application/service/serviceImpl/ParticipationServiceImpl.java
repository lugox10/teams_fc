package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ParticipationConfirmationDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.ParticipationStatusDTO;
import com.lugo.teams_fc.application.dto.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ParticipationServiceImpl implements ParticipationService {

    private static final Logger log = LoggerFactory.getLogger(ParticipationServiceImpl.class);

    private final PlayerRepository playerRepo;
    private final MatchService matchService;
    private final ParticipationPlayerRepository participationRepo;
    private final PlayerStatsRepository statsRepo;

    public ParticipationServiceImpl(PlayerRepository playerRepo,
                                    MatchService matchService,
                                    ParticipationPlayerRepository participationRepo,
                                    PlayerStatsRepository statsRepo) {
        this.playerRepo = playerRepo;
        this.matchService = matchService;
        this.participationRepo = participationRepo;
        this.statsRepo = statsRepo;
    }

    // ------------------ Confirmaciones ------------------

    @Override
    @Transactional
    public ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = obtenerOcrearParticipacion(jugador, encuentro);

        if (Boolean.TRUE.equals(participacion.isAsistenciaConfirmada()) && !participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya estás confirmado en este encuentro. No puedes reconfirmar ni cambiar tu posición.");
        }

        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya habías cancelado tu participación. No puedes volver a confirmarla.");
        }

        PlayingPosition posicion = validarYObtenerPosicion(dto.getPosicion());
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

    // ------------------ Cancels ------------------

    @Transactional
    public void cancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime fechaHoraEncuentro = LocalDateTime.of(encuentro.getFecha(), encuentro.getHoraInicio());

        if (ahora.isAfter(fechaHoraEncuentro.minusHours(2))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes cancelar tu asistencia faltando menos de 2 horas");
        }

        ParticipationPlayer participacion = participationRepo
                .findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No estás registrado o ya cancelaste"));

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

    // ------------------ Estado consolidado (único método) ------------------

    /**
     * Devuelve un ParticipationStatusDTO completo.
     * - Si hay encuentro activo: devuelve info del encuentro y de la participación en ese encuentro (si existe).
     * - Si NO hay encuentro activo: intenta devolver la última participación registrada del jugador (fallback),
     *   con sus datos de equipo/posición y los datos del encuentro asociado.
     * - Siempre devuelve un DTO no nulo (campos por defecto cuando no hay información).
     */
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

        // Si no hay match y no hay participacion -> DTO vacío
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
            // Hay match pero el jugador no está registrado -> devolvemos datos del match (no confirmado)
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

    // ------------------ Helpers útiles para la UI (posiciones / chequeo encuentro) ------------------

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

        // usa la versión FETCH (la declaraste en el repositorio JPA)
        Optional<ParticipationPlayer> optPart =
                participationRepo.findByJugadorIdAndEncuentroIdFetchEquipoEncuentro(jugador.getId(), encuentroId);

        if (optPart.isEmpty()) {
            log.warn("No se encontró participación para jugadorId={} en encuentroId={}", jugador.getId(), encuentroId);
            return Optional.empty();
        }

        log.info("Participación encontrada -> participationId={}", optPart.get().getId());
        return optPart.map(ParticipationPlayerMapper::toDTO);
    }



    @Override
    public List<PositionDisponibilidadDTO> obtenerPosicionesDisponiblesDelEncuentroActual() {
        Match encuentro = validarEncuentroActivo();

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId());

        Map<PlayingPosition, Long> ocupadas = confirmados.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(
                        ParticipationPlayer::getPosicionDeJuego,
                        Collectors.counting()
                ));

        Map<PlayingPosition, Integer> maximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        List<PositionDisponibilidadDTO> resultado = new ArrayList<>();
        for (Map.Entry<PlayingPosition, Integer> entry : maximos.entrySet()) {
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
        Map<PlayingPosition, Integer> globalMaximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        long totalConfirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();

        if (totalConfirmados >= 18) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Encuentro completo (18 jugadores). No se aceptan más confirmaciones.");
        }

        int maxGlobalPos = globalMaximos.getOrDefault(posicion, 0);
        long ocupadosGlobalPos = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() == posicion)
                .count();
        if (ocupadosGlobalPos >= maxGlobalPos) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La posición " + posicion.name() + " ya está completa para el encuentro.");
        }

        if (posicion == PlayingPosition.ARQUERO) {
            if (jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los arqueros reales pueden elegir esa posición.");
            }
            if (totalConfirmados < 16) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Esperá a que se llenen otros puestos antes de confirmar como arquero");
            }
        }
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

        if (countA >= 9 && countB >= 9) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ambos equipos ya están completos (9 jugadores cada uno).");
        }

        Map<PlayingPosition, Integer> perTeamMax = Map.of(
                PlayingPosition.ARQUERO, 1,
                PlayingPosition.DEFENSA, 2,
                PlayingPosition.MEDIOCAMPISTA, 2,
                PlayingPosition.VOLANTE, 2,
                PlayingPosition.DELANTERO, 1,
                PlayingPosition.THE_BEST_PLAYER, 1
        );

        Map<PlayingPosition, Long> posCountA = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoA.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        Map<PlayingPosition, Long> posCountB = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoB.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        java.util.function.BiPredicate<Map<PlayingPosition, Long>, Team> tieneCupoParaPos = (posCounts, team) -> {
            int max = perTeamMax.getOrDefault(posicion, 0);
            long ocup = posCounts.getOrDefault(posicion, 0L);
            return ocup < max;
        };

        boolean equipoAValido = countA < 9 && tieneCupoParaPos.test(posCountA, equipoA);
        boolean equipoBValido = countB < 9 && tieneCupoParaPos.test(posCountB, equipoB);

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
}
