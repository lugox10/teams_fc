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

    public MatchServiceImpl (MatchRepository matchRepo, ParticipationPlayerRepository participationRepo, TeamRepository teamRepo, PlayerStatsRepository statsRepo, TeamMapper teamMapper, MatchMapper matchMapper) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
    }

    private static final Logger logger = LoggerFactory.getLogger(MatchServiceImpl.class);
    @Override
    @Transactional(readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual() {
        logger.debug("verEncuentroActual(): buscando encuentro con estado ACTUAL en BD");
        Optional<Match> optMatch = matchRepo.findByEstado(EstadoEncuentro.ACTUAL);

        if (optMatch.isEmpty()) {
            logger.debug("verEncuentroActual(): no hay encuentro ACTUAL");
            return null; // <-- queremos devolver null para que la vista pública lo maneje
        }

        Match match = optMatch.get();

        // obtener confirmados (no cancelados y con asistencia confirmada)
        List<ParticipationPlayer> confirmados = participationRepo
                .findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        logger.debug("verEncuentroActual(): encuentro encontrado id={}, confirmados={}", match.getId(), confirmados.size());

        // mapear a DTO usando el mapper que ya tenés
        try {
            return SeeCurrentMeetingMapper.toDTO(match, confirmados);
        } catch (Exception e) {
            logger.error("verEncuentroActual(): error mapeando a DTO", e);
            // En caso de fallo inesperado en el mapping, devolvemos null para evitar 500/Whitelabel en la vista pública
            return null;
        }
    }



    @Override
    public Optional<Match> verEncuentroSegunCrud() {
        return matchRepo.findCurrentMatch();
    }

    @Override
    @Transactional
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual() {
        Optional<Match> opt = matchRepo.findByEstado(EstadoEncuentro.ACTUAL);

        // Si no hay encuentro, devolvemos lista vacía
        if (opt.isEmpty()) return Collections.emptyList();

        Match match = opt.get();

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        return confirmados.stream()
                .map(JugadorParaRegistroMapper::toDto)
                .toList();
    }


    // 🔹 Crear un nuevo encuentro (solo si no hay uno ACTUAL)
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

    // 🔹 Cerrar encuentro actual (lanzar excepción solo si se espera que exista)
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
        if (id == null) return crearDetalleDTOVacio();

        return matchRepo.findById(id)
                .map(match -> {
                    List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId());
                    List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                            .map(ParticipationPlayerMapper::toDTO)
                            .toList();
                    MatchDetalleDTO detalle = matchMapper.toDetalleDTO(match, jugadoresDTO);
                    Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                            .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                            .collect(Collectors.groupingBy(ParticipationPlayerDTO::getPosicionDeJuego, Collectors.counting()));
                    detalle.setCantidadPorPosicion(conteo);
                    return detalle;
                })
                .orElse(crearDetalleDTOVacio());
    }

    private MatchDetalleDTO crearDetalleDTOVacio() {
        MatchDetalleDTO dto = new MatchDetalleDTO();
        dto.setJugadoresConfirmados(0); // 🔹 corregido: int
        dto.setJornada("Sin encuentro");
        dto.setUbicacion("N/A");
        dto.setFecha(null);
        dto.setHoraInicio(null);
        dto.setDuracion(0);
        dto.setTipoDeCancha("N/A");
        dto.setSinEncuentro(true);
        return dto;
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
