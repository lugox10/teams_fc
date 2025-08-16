package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.mapper.JugadorParaRegistroMapper;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.mapper.TeamMapper;
import com.lugo.teams_fc.application.service.MatchService;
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
import java.util.stream.Collectors;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;
    private final TeamRepository teamRepo;
    private final PlayerStatsRepository statsRepo;
    private final TeamMapper teamMapper;
    private final MatchMapper matchMapper;

    public MatchServiceImpl (MatchRepository matchRepo, ParticipationPlayerRepository participationRepo, TeamRepository teamRepo, PlayerStatsRepository statsRepo, TeamMapper teamMapper, MatchMapper matchMapper) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
    }

    @Override
    @Transactional (readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual () {
        try {
            Optional<Match> optMatch = matchRepo.findByEstado (EstadoEncuentro.ACTUAL);

            if (optMatch.isEmpty ()) {
                SeeCurrentMeetingDTO emptyDto = new SeeCurrentMeetingDTO ();
                emptyDto.setSinEncuentro (true);
                return emptyDto;
            }

            Match match = optMatch.get ();

            List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse (match.getId ()).stream ().filter (ParticipationPlayer :: isAsistenciaConfirmada).toList ();

            Map<String, List<SeeCurrentMeetingDTO.JugadorDTO>> jugadoresPorEquipo = confirmados.stream ().filter (p -> p.getEquipo () != null).collect (Collectors.groupingBy (p -> p.getEquipo ().getNombre (), Collectors.mapping (p -> {
                SeeCurrentMeetingDTO.JugadorDTO j = new SeeCurrentMeetingDTO.JugadorDTO ();
                j.setUsername (p.getJugador ().getUserName ());
                j.setPosicion (p.getPosicionDeJuego () != null ? p.getPosicionDeJuego ().name () : "Sin posición");
                j.setGolesMarcados (p.getGolesMarcados ());
                j.setAsistencias (p.getAsistencias ());
                return j;
            }, Collectors.toList ())));

            List<SeeCurrentMeetingDTO.EquipoDTO> equipos = jugadoresPorEquipo.entrySet ().stream ().map (e -> {
                SeeCurrentMeetingDTO.EquipoDTO equipo = new SeeCurrentMeetingDTO.EquipoDTO ();
                equipo.setNombre (e.getKey ());
                equipo.setJugadores (e.getValue ());
                // Si se quiere, se puede tomar observaciones / goles del Team si existen:
                if (! e.getValue ().isEmpty ()) {
                    ParticipationPlayer any = confirmados.stream ().filter (p -> p.getEquipo () != null && p.getEquipo ().getNombre ().equals (e.getKey ())).findFirst ().orElse (null);
                    if (any != null && any.getEquipo () != null) {
                        equipo.setObservacionesTeam (any.getEquipo ().getObservacionesTeam ());
                        equipo.setGolesMarcados (any.getEquipo ().getGolesMarcados ());
                    }
                }
                return equipo;
            }).toList ();

            SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO ();
            dto.setId (match.getId ());
            dto.setFecha (match.getFecha ());
            dto.setJornada (match.getJornada ());
            dto.setUbicacion (match.getUbicacion ());
            dto.setEquipos (equipos);
            dto.setTipoDeCancha (match.getTipoDeCancha ());
            dto.setDuracion (match.getDuracion ());
            dto.setHoraInicio (match.getHoraInicio ());
            dto.setFotoCancha (match.getFotoCancha ());
            dto.setObservaciones (match.getObservaciones ());
            dto.setSinEncuentro (false);

            return dto; // ¡Este return faltaba!

        } catch (Exception e) {
            SeeCurrentMeetingDTO errorDto = new SeeCurrentMeetingDTO ();
            errorDto.setSinEncuentro (true);
            return errorDto;
        }
    }
    @Override
    public Optional<Match> verEncuentroSegunCrud() {
        return matchRepo.findCurrentMatch();
    }

    @Transactional
    @Override
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual() {
        // --- NUEVO: no lanzamos excepción, devolvemos lista vacía si no hay encuentro ACTUAL ---
        Optional<Match> opt = matchRepo.findByEstado(EstadoEncuentro.ACTUAL);
        if (opt.isEmpty()) return Collections.emptyList();

        Match match = opt.get();

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId()).stream()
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

        Match nuevo = matchRepo.save(crearEntidadMatchBase(dto));

        Team equipoA = teamRepo.save(crearEquipo(dto.getEquipoA().getNombre(), nuevo));
        Team equipoB = teamRepo.save(crearEquipo(dto.getEquipoB().getNombre(), nuevo));

        nuevo.setEquipoA(equipoA);
        nuevo.setEquipoB(equipoB);

        return matchRepo.save(nuevo);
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
        match.setEstado(EstadoEncuentro.ACTUAL);
        match.setFotoCancha(dto.getRutaFotoCancha());
        match.setObservaciones(dto.getObservaciones());
        return match;
    }

    private Team crearEquipo(String nombre, Match match) {
        Team team = new Team();
        team.setNombre(nombre);
        team.setEncuentro(match);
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
        return matchRepo.findMatchesInWeek(desde, hasta).stream()
                .map(match -> {
                    MatchResumenDTO dto = new MatchResumenDTO();
                    dto.setId(match.getId());
                    dto.setFecha(match.getFecha());
                    dto.setJornada(match.getJornada());
                    dto.setUbicacion(match.getUbicacion());
                    dto.setEstado(match.getEstado());
                    dto.setJugadoresConfirmados(match.getCantidadJugadoresConfirmados());
                    dto.setGolesEquipoA(Optional.ofNullable(match.getGolesEquipoA()).orElse(0));
                    dto.setGolesEquipoB(Optional.ofNullable(match.getGolesEquipoB()).orElse(0));
                    dto.setEquipoA(teamMapper.toDTO(match.getEquipoA()));
                    dto.setEquipoB(teamMapper.toDTO(match.getEquipoB()));
                    dto.setObservaciones(match.getObservaciones());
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
        if (!matchRepo.existsByEstado(EstadoEncuentro.CANCELADO)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el encuentro con ID: " + id);
        }
        matchRepo.deleteById(id);
    }

    @Override
    @Transactional
    public Match guardarEncuentro(Match match) {
        return matchRepo.save(match);
    }
}
