package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.mapper.*;
import com.lugo.teams_fc.application.service.MatchService;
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
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final TeamRepository teamRepo;
    private final PlayerStatsRepository statsRepo;
    private final TeamMapper teamMapper;
    private final MatchMapper matchMapper;

    public MatchServiceImpl(
            MatchRepository matchRepo,
            ParticipationPlayerRepository participationRepo,
            TeamRepository teamRepo,
            PlayerStatsRepository statsRepo,
            TeamMapper teamMapper,
            MatchMapper matchMapper
    ) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
    }


    @Override
    @Transactional(readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual() {
        // traer el match (como lo hacías antes)
        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro pendiente"));

        // forzar inicialización de equipos por si hay lazy-loading (evita NPE en Thymeleaf)
        if (match.getEquipoA() != null) {
            // acceso seguro para inicializar proxy
            match.getEquipoA().getNombre();
        }
        if (match.getEquipoB() != null) {
            match.getEquipoB().getNombre();
        }

        // obtener participaciones del encuentro (no canceladas) y solo confirmadas
        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        // agrupar por nombre de equipo (con fallback si equipo o nombre son null)
        Map<String, List<SeeCurrentMeetingDTO.JugadorDTO>> jugadoresPorEquipo = confirmados.stream()
                .collect(Collectors.groupingBy(
                        p -> {
                            if (p.getEquipo() != null && p.getEquipo().getNombre() != null && !p.getEquipo().getNombre().isBlank()) {
                                return p.getEquipo().getNombre();
                            }
                            // fallback: si equipo null, usar equipoA/equipoB del match o "Sin equipo"
                            Team fallbackTeam = p.getEquipo();
                            if (fallbackTeam == null) {
                                // intentar deducir por igualdad de ids (si equipo id existe en participacion)
                                return "Sin equipo";
                            }
                            return "Sin equipo";
                        },
                        Collectors.mapping(p -> {
                            SeeCurrentMeetingDTO.JugadorDTO j = new SeeCurrentMeetingDTO.JugadorDTO();
                            j.setUsername(p.getJugador().getUserName());
                            j.setPosicion(p.getPosicionDeJuego() != null ? p.getPosicionDeJuego().name() : "N/A");
                            j.setGolesMarcados(Optional.ofNullable(p.getGolesMarcados()).orElse(0));
                            j.setAsistencias(Optional.ofNullable(p.getAsistencias()).orElse(0));
                            return j;
                        }, Collectors.toList())
                ));

        // Crear lista de equipos a partir de la agrupación
        List<SeeCurrentMeetingDTO.EquipoDTO> equipos = jugadoresPorEquipo.entrySet().stream()
                .map(e -> {
                    SeeCurrentMeetingDTO.EquipoDTO equipo = new SeeCurrentMeetingDTO.EquipoDTO();
                    equipo.setNombre(e.getKey());
                    equipo.setJugadores(e.getValue());
                    return equipo;
                })
                .toList();

        // Si no hay jugadores confirmados o no hubo asociación por nombre, agregar los equipos del match
        if (equipos.isEmpty()) {
            if (match.getEquipoA() != null) {
                SeeCurrentMeetingDTO.EquipoDTO ea = new SeeCurrentMeetingDTO.EquipoDTO();
                ea.setNombre(Optional.ofNullable(match.getEquipoA().getNombre()).orElse("Equipo A"));
                ea.setJugadores(List.of());
                equipos = new ArrayList<>(equipos);
                equipos.add(ea);
            }
            if (match.getEquipoB() != null) {
                SeeCurrentMeetingDTO.EquipoDTO eb = new SeeCurrentMeetingDTO.EquipoDTO();
                eb.setNombre(Optional.ofNullable(match.getEquipoB().getNombre()).orElse("Equipo B"));
                eb.setJugadores(List.of());
                equipos = new ArrayList<>(equipos);
                equipos.add(eb);
            }
        }

        // armar DTO final (similar al tuyo, con algunos campos extra por seguridad)
        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();
        dto.setId(match.getId());
        dto.setFecha(match.getFecha());
        dto.setJornada(match.getJornada());
        dto.setUbicacion(match.getUbicacion());
        dto.setEquipos(equipos);
        dto.setTipoDeCancha(match.getTipoDeCancha());
        dto.setDuracion(match.getDuracion());
        dto.setHoraInicio(match.getHoraInicio());
        dto.setFotoCancha(match.getFotoCancha());
        dto.set(Optional.ofNullable(match.getGolesEquipoA()).orElse(0) + Optional.ofNullable(match.getGolesEquipoB()).orElse(0));

        return dto;
    }





    @Override
    public Optional<Match> verEncuentroSegunCrud() {
        return matchRepo.findCurrentMatch();
    }

    @Override
    @Transactional
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual() {
        Optional<Match> matchOpt = matchRepo.findCurrentMatch();
        Match match = matchOpt.get(); // dummy o real

        if (match.getId() == null) {
            return List.of(); // no hay jugadores si es dummy
        }

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        return confirmados.stream()
                .map(JugadorParaRegistroMapper::toDto)
                .toList();
    }


    @Override
    @Transactional
    public Match crearEncuentro(MatchDTO dto) {
        if (matchRepo.existsByEstado(EstadoEncuentro.ACTUAL)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay un encuentro pendiente.");
        }

        // 1) Crear entidad base y guardar para obtener ID
        Match nuevo = crearEntidadMatchBase(dto);
        nuevo = matchRepo.save(nuevo);

        // 2) Preparar nombres/observaciones desde DTO (safe null checks)
        String nombreA = dto.getEquipoA() != null ? dto.getEquipoA().getNombre() : "Equipo A";
        String obsA = dto.getEquipoA() != null ? dto.getEquipoA().getObservacionesTeam() : "";

        String nombreB = dto.getEquipoB() != null ? dto.getEquipoB().getNombre() : "Equipo B";
        String obsB = dto.getEquipoB() != null ? dto.getEquipoB().getObservacionesTeam() : "";

        // 3) Crear y guardar equipos apuntando al match ya guardado
        Team equipoA = crearEquipo(nombreA, obsA, nuevo);
        Team equipoB = crearEquipo(nombreB, obsB, nuevo);

        equipoA = teamRepo.save(equipoA);
        equipoB = teamRepo.save(equipoB);

        // 4) Asociar equipos al match y persistir
        nuevo.setEquipoA(equipoA);
        nuevo.setEquipoB(equipoB);

        return matchRepo.save(nuevo);
    }


    // 🔹 Métodos privados originales (sin cambios, limpios)
    private Match crearEntidadMatchBase(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setHoraInicio(dto.getHoraInicio());
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        match.setEstado(EstadoEncuentro.ACTUAL);
        match.setFotoCancha(dto.getRutaFotoCancha());
        match.setObservaciones(dto.getObservaciones());
        match.setGolesEquipoA(Optional.ofNullable(dto.getGolesEquipoA()).orElse(0));
        match.setGolesEquipoB(Optional.ofNullable(dto.getGolesEquipoB()).orElse(0));

        return match;
    }

    private Team crearEquipo(String nombre, String observaciones, Match match) {
        Team team = new Team();
        team.setNombre(Optional.ofNullable(nombre).orElse("Equipo"));
        team.setEncuentro(match);
        team.setGolesMarcados(0);
        team.setObservacionesTeam(Optional.ofNullable(observaciones).orElse(""));
        return team;
    }



    @Override
    @Transactional
    public MatchDetalleDTO cerrarEncuentroActual() {
        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro pendiente"));

        match.setEstado(EstadoEncuentro.FINALIZADO);
        matchRepo.save(match);

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());

        Map<PlayingPosition, Long> cantidadPorPosicion = participaciones.stream()
                .collect(Collectors.groupingBy(ParticipationPlayer::getPosicionDeJuego, Collectors.counting()));

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO dto = matchMapper.toDetalleDTO(match, jugadoresDTO);
        dto.setCantidadPorPosicion(cantidadPorPosicion);

        return dto;
    }

    @Override
    @Transactional
    public MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto) {
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        cierreDto.getEstadisticas().forEach(stat -> {
            ParticipationPlayer p = participationRepo.findByEncuentroIdAndJugador_UserName(encuentroId, stat.getUserName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada: " + stat.getUserName()));

            p.setGolesMarcados(stat.getGoles());
            p.setAsistencias(stat.getAsistencias());
            participationRepo.save(p);

            statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(gs -> {
                gs.setTotalGoles(gs.getTotalGoles() + stat.getGoles());
                gs.setTotalAsistencias(gs.getTotalAsistencias() + stat.getAsistencias());
                statsRepo.save(gs);
            });
        });

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        int golesEquipoA = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoA()))
                .mapToInt(ParticipationPlayer::getGolesMarcados)
                .sum();

        int golesEquipoB = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoB()))
                .mapToInt(ParticipationPlayer::getGolesMarcados)
                .sum();

        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        match.setEstado(EstadoEncuentro.FINALIZADO);
        match.setObservaciones(cierreDto.getObservacionesGenerales());
        matchRepo.save(match);

        if (match.getEquipoA() != null) {
            match.getEquipoA().setGolesMarcados(golesEquipoA);
            match.getEquipoA().setObservacionesTeam (cierreDto.getObservacionesEquipoA());
            teamRepo.save(match.getEquipoA());
        }

        if (match.getEquipoB() != null) {
            match.getEquipoB().setGolesMarcados(golesEquipoB);
            match.getEquipoB().setObservacionesTeam (cierreDto.getObservacionesEquipoB());
            teamRepo.save(match.getEquipoB());
        }

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO detalle = matchMapper.toDetalleDTO(match, jugadoresDTO);

        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(ParticipationPlayerDTO::getPosicionDeJuego, Collectors.counting()));
        detalle.setCantidadPorPosicion(conteo);

        return detalle;
    }

    @Transactional
    @Override
    public void guardarEstadisticasDelEncuentro(Long encuentroId, EncuentroCierreDTO dto) {
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        match.setGolesEquipoA(dto.getGolesEquipoA());
        match.setGolesEquipoB(dto.getGolesEquipoB());
        matchRepo.save(match);

        dto.getEstadisticas().forEach(stat -> {
            ParticipationPlayer p = participationRepo.findByEncuentroIdAndJugador_UserName(encuentroId, stat.getUserName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada: " + stat.getUserName()));

            p.setGolesMarcados(stat.getGoles());
            p.setAsistencias(stat.getAsistencias());
            participationRepo.save(p);

            statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(gs -> {
                gs.setTotalGoles(gs.getTotalGoles() + stat.getGoles());
                gs.setTotalAsistencias(gs.getTotalAsistencias() + stat.getAsistencias());
                statsRepo.save(gs);
            });
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<JugadorParaRegistroDTO> obtenerJugadoresParaRegistro(Long encuentroId) {
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(encuentroId);

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .map(JugadorParaRegistroMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MatchDetalleDTO obtenerDetalleDelEncuentro(Long id) {
        Match match = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        return matchMapper.toDetalleDTO(match, jugadoresDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechas(LocalDate desde, LocalDate hasta) {
        return matchRepo.findMatchesInWeek(desde, hasta)
                .stream()
                .map(match -> {
                    MatchResumenDTO dto = new MatchResumenDTO();
                    dto.setId(match.getId());
                    dto.setFecha(match.getFecha());
                    dto.setJornada(match.getJornada());
                    dto.setEstado(match.getEstado());
                    dto.setJugadoresConfirmados(match.getCantidadJugadoresConfirmados());
                    dto.setGolesEquipoA(Optional.ofNullable(match.getGolesEquipoA()).orElse(0));
                    dto.setGolesEquipoB(Optional.ofNullable(match.getGolesEquipoB()).orElse(0));
                    dto.setEquipoA(teamMapper.toDTO(match.getEquipoA()));
                    dto.setEquipoB(teamMapper.toDTO(match.getEquipoB()));
                    return dto;
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Match> listarTodosLosEncuentros() {
        return matchRepo.findAll();
    }

    @Override
    @Transactional
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Match existente = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        if (existente.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "⚠️ Solo se puede editar el encuentro actual.");
        }

        existente.setFecha(dto.getFecha());
        existente.setJornada(dto.getJornada());
        existente.setHoraInicio(dto.getHoraInicio());
        existente.setUbicacion(dto.getUbicacion());
        existente.setTipoDeCancha(dto.getTipoDeCancha());
        existente.setDuracion(dto.getDuracion());
        existente.setClima(dto.getClima());

        if (existente.getEquipoA() != null && dto.getEquipoA() != null) {
            existente.getEquipoA().setNombre(dto.getEquipoA().getNombre());
        }
        if (existente.getEquipoB() != null && dto.getEquipoB() != null) {
            existente.getEquipoB().setNombre(dto.getEquipoB().getNombre());
        }

        return matchRepo.save(existente);
    }

    @Override
    @Transactional
    public void eliminarEncuentro(Long id) {
        Match match = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el encuentro con ID: " + id));
        match.setEstado(EstadoEncuentro.CANCELADO);
        matchRepo.save(match);
        // si luego necesitas borrado físico, lo haces con otra llamada explícita
    }

    @Override
    @Transactional
    public Match guardarEncuentro(Match match) {
        if (match.getEstado() == null) {
            match.setEstado(EstadoEncuentro.ACTUAL);
        }
        if (match.getGolesEquipoA() == null) match.setGolesEquipoA(0);
        if (match.getGolesEquipoB() == null) match.setGolesEquipoB(0);
        return matchRepo.save(match);
    }
}
