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

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ParticipationServiceImpl implements ParticipationService {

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

    @Override
    @Transactional
    public ParticipationPlayerDTO confirmarParticipacion(String userName, ParticipationConfirmationDTO dto) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = obtenerOcrearParticipacion(jugador, encuentro);

        // Si ya confirmado (y no cancelado) -> bloquear (evita reconfirmaciones)
        if (Boolean.TRUE.equals(participacion.isAsistenciaConfirmada()) && !participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya estás confirmado en este encuentro, crack. No puedes reconfirmar ni cambiar tu posición.");
        }

        // Si la participación existe y está cancelada -> no permitir volver a confirmar
        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya habías cancelado tu participación. No puedes volver a confirmarla.");
        }

        // Posición solicitada
        PlayingPosition posicion = validarYObtenerPosicion(dto.getPosicion());

        // Validaciones generales (globales y por posición)
        validarCuposDisponibles(encuentro, jugador, posicion);

        // Asignar equipo respetando límites por equipo y por posición
        Team equipoAsignado = asignarEquipo(encuentro, jugador, posicion);

        // Confirmar
        participacion.setAsistenciaConfirmada(true);
        participacion.setPosicionDeJuego(posicion);
        participacion.setFueArquero(posicion == PlayingPosition.ARQUERO);
        participacion.setEquipo(equipoAsignado);

        ParticipationPlayer saved = participationRepo.save(participacion);

        // Actualizar estadísticas
        actualizarEstadisticas(jugador, posicion);

        return ParticipationPlayerMapper.toDTO(saved);
    }

    @Override
    public ParticipationStatusDTO obtenerEstadoDetalladoParticipacion(String userName) {
        Player jugador = playerRepo.findByUserNameIgnoreCase(userName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado"));

        Match encuentro = validarEncuentroActivo();

        Optional<ParticipationPlayer> op = participationRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugador.getId(), encuentro.getId());

        if (op.isPresent() && op.get().isAsistenciaConfirmada()) {
            ParticipationPlayer p = op.get();
            return new ParticipationStatusDTO(
                    true,
                    p.getEquipo() != null ? p.getEquipo().getNombre() : null,
                    p.getPosicionDeJuego(),
                    encuentro.getId()
            );
        }

        // si existe participación pero no confirmada, devolvemos false con encuentroId
        return new ParticipationStatusDTO(false, null, null, encuentro.getId());
    }

    @Override
    public boolean hayEncuentroActivo() {
        return matchService.verEncuentroSegunCrud().isPresent();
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

        // Global maxima = per-team * 2 (según tu especificación)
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
            int ocupados = ocupadas.getOrDefault(pos, 0L).intValue();
            int disponibles = Math.max(0, total - ocupados);

            resultado.add(new PositionDisponibilidadDTO(
                    pos.name(),
                    total,
                    ocupados,
                    disponibles
            ));
        }

        return resultado;
    }

    @Override
    public ParticipationPlayerDTO adminConfirmarParticipacion(String userName, String posicion) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO();
        dto.setPosicion(posicion);
        return confirmarParticipacion(userName, dto);
    }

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

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroIdAndCanceladaFalse(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No estás registrado o ya cancelaste"));

        participacion.setCancelada(true);
        participationRepo.save(participacion);

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estadísticas del jugador no encontradas"));

        stats.registrarCancelacionParticipacion(participacion.getPosicionDeJuego());

        // Actualizar posición más frecuente solo con participaciones activas
        List<ParticipationPlayer> participacionesActivas = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        stats.actualizarPosicionMasFrecuente(participacionesActivas);

        statsRepo.save(stats);
    }

    @Transactional
    public void adminCancelarParticipacion(String userName) {
        Player jugador = validarJugadorExistente(userName);
        Match encuentro = validarEncuentroActivo();

        ParticipationPlayer participacion = participationRepo.findByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No está registrado en el encuentro"));

        if (participacion.isCancelada()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La participación ya está cancelada");
        }

        participacion.setCancelada(true);
        participationRepo.save(participacion);

        PlayerStats stats = statsRepo.findByJugadorId(jugador.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estadísticas del jugador no encontradas"));

        stats.registrarCancelacionParticipacion(participacion.getPosicionDeJuego());

        List<ParticipationPlayer> participacionesActivas = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        stats.actualizarPosicionMasFrecuente(participacionesActivas);

        statsRepo.save(stats);
    }

    // ----- Métodos privados -----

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
            // NO "resucitamos" participaciones canceladas: si estaba cancelada -> no se puede volver a confirmar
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
        // Global maxima (por tu especificación 9v9)
        Map<PlayingPosition, Integer> globalMaximos = Map.of(
                PlayingPosition.ARQUERO, 2,
                PlayingPosition.DEFENSA, 4,
                PlayingPosition.VOLANTE, 4,
                PlayingPosition.MEDIOCAMPISTA, 4,
                PlayingPosition.DELANTERO, 2,
                PlayingPosition.THE_BEST_PLAYER, 2
        );

        // 1) tope global de jugadores (18)
        long totalConfirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();

        if (totalConfirmados >= 18) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Encuentro completo (18 jugadores). No se aceptan más confirmaciones.");
        }

        // 2) tope global por posición
        int maxGlobalPos = globalMaximos.getOrDefault(posicion, 0);
        long ocupadosGlobalPos = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() == posicion)
                .count();
        if (ocupadosGlobalPos >= maxGlobalPos) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La posición " + posicion.name() + " ya está completa para el encuentro.");
        }

        // 3) restricción especial de arquero: solo arqueros reales y confirmar al final
        if (posicion == PlayingPosition.ARQUERO) {
            if (jugador.getPlayingPosition() != PlayingPosition.ARQUERO) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los arqueros reales pueden elegir esa posición.");
            }
            // permitimos arqueros solo si quedan como máximo 2 plazas por completar (es decir, hay >=16 confirmados)
            if (totalConfirmados < 16) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Esperá a que se llenen otros puestos antes de confirmar como arquero");
            }
        }
    }

    /**
     * Asigna equipo tratando de balancear y respetando:
     * - Límite por equipo: 9 jugadores
     * - Límite por posición por equipo (según tu distribución)
     * Si no hay equipo con cupo para esa posición se lanza 409.
     */
    private Team asignarEquipo(Match encuentro, Player jugador, PlayingPosition posicion) {
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();

        if (equipoA == null || equipoB == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Equipos no configurados en el encuentro");
        }

        // contadores por equipo
        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentro.getId())
                .stream().filter(ParticipationPlayer::isAsistenciaConfirmada).collect(Collectors.toList());

        long countA = confirmados.stream().filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoA.getId())).count();
        long countB = confirmados.stream().filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoB.getId())).count();

        if (countA >= 9 && countB >= 9) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ambos equipos ya están completos (9 jugadores cada uno).");
        }

        // límites por equipo (según tu spec)
        Map<PlayingPosition, Integer> perTeamMax = Map.of(
                PlayingPosition.ARQUERO, 1,
                PlayingPosition.DEFENSA, 2,
                PlayingPosition.MEDIOCAMPISTA, 2,
                PlayingPosition.VOLANTE, 2,
                PlayingPosition.DELANTERO, 1,
                PlayingPosition.THE_BEST_PLAYER, 1
        );

        // contar posiciones por equipo
        Map<PlayingPosition, Long> posCountA = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoA.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        Map<PlayingPosition, Long> posCountB = confirmados.stream()
                .filter(p -> p.getEquipo() != null && Objects.equals(p.getEquipo().getId(), equipoB.getId()))
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        // helper para comprobar si un equipo tiene slot para la posición
        java.util.function.BiPredicate<Map<PlayingPosition, Long>, Team> tieneCupoParaPos = (posCounts, team) -> {
            int max = perTeamMax.getOrDefault(posicion, 0);
            long ocup = posCounts.getOrDefault(posicion, 0L);
            long totalJugadoresEquipo = Objects.equals(team.getId(), equipoA.getId()) ? countA : countB;
            return ocup < max && totalJugadoresEquipo < 9;
        };

        // Preferir equipo con menos jugadores (balance)
        Team preferido = (countA <= countB) ? equipoA : equipoB;
        Team alterno = preferido == equipoA ? equipoB : equipoA;
        Map<PlayingPosition, Long> preferidoPosCounts = preferido == equipoA ? posCountA : posCountB;
        Map<PlayingPosition, Long> alternoPosCounts = preferido == equipoA ? posCountB : posCountA;

        // Asignación específica para arquero: si ya hay arquero en uno -> poner en el otro;
        if (posicion == PlayingPosition.ARQUERO) {
            boolean aTieneArq = posCountA.getOrDefault(PlayingPosition.ARQUERO, 0L) >= 1;
            boolean bTieneArq = posCountB.getOrDefault(PlayingPosition.ARQUERO, 0L) >= 1;

            if (!aTieneArq && countA < 9) return equipoA;
            if (!bTieneArq && countB < 9) return equipoB;

            // si ambos tienen arq o ambos no, intentar el preferido si tiene cupo, si no alterno
            if (tieneCupoParaPos.test(preferidoPosCounts, preferido)) return preferido;
            if (tieneCupoParaPos.test(alternoPosCounts, alterno)) return alterno;

            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay cupo de arquero disponible en ningún equipo.");
        }

        // Para otras posiciones: intentar equipo preferido, si no cupo intentar alterno
        if (tieneCupoParaPos.test(preferidoPosCounts, preferido)) {
            return preferido;
        } else if (tieneCupoParaPos.test(alternoPosCounts, alterno)) {
            return alterno;
        } else {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No hay cupo disponible para tu posición en ninguno de los equipos: " + posicion.name());
        }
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

        List<ParticipationPlayer> historial = participationRepo.findByJugadorIdAndCanceladaFalse(jugador.getId());
        historial = historial.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());

        stats.actualizarPosicionMasFrecuente(historial);
        statsRepo.save(stats);
    }
}
