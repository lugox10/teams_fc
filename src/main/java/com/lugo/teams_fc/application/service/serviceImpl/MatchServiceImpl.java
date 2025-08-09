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

    public MatchServiceImpl(
            MatchRepository matchRepo,
            ParticipationPlayerRepository participationRepo,
            TeamRepository teamRepo,
            PlayerStatsRepository statsRepo,
            TeamMapper teamMapper,
            MatchMapper matchMapper // 👈 nuevo
    ) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper; // 👈 asignación
    }


    @Override
    @Transactional(readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual() {
        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro pendiente"));


        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroId(match.getId()).stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();


        Map<String, List<SeeCurrentMeetingDTO.JugadorDTO>> jugadoresPorEquipo = confirmados.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getEquipo().getNombre(),
                        Collectors.mapping(p -> {
                            SeeCurrentMeetingDTO.JugadorDTO j = new SeeCurrentMeetingDTO.JugadorDTO();
                            j.setUsername(p.getJugador().getUserName());
                            j.setPosicion(p.getPosicionDeJuego().name());
                            return j;
                        }, Collectors.toList())
                ));

        // Crear lista de equipos
        List<SeeCurrentMeetingDTO.EquipoDTO> equipos = jugadoresPorEquipo.entrySet().stream()
                .map(e -> {
                    SeeCurrentMeetingDTO.EquipoDTO equipo = new SeeCurrentMeetingDTO.EquipoDTO();
                    equipo.setNombre(e.getKey());
                    equipo.setJugadores(e.getValue());
                    return equipo;
                })
                .toList();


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

        return dto;
    }


    @Override
    public Optional<Match> verEncuentroSegunCrud() {
        return matchRepo.findCurrentMatch();
    }


    @Transactional
    @Override
    public List<JugadorParaRegistroDTO> listarConfirmadosDelEncuentroActual () {
        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro en curso"));

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroId(match.getId())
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

        Match nuevo = matchRepo.save(crearEntidadMatchBase(dto)); // 👈 ✅ Match se guarda aquí, ya tiene ID

        Team equipoA = teamRepo.save(crearEquipo(dto.getNombreEquipoA(), nuevo));
        Team equipoB = teamRepo.save(crearEquipo(dto.getNombreEquipoB(), nuevo));

        nuevo.setEquipoA(equipoA);
        nuevo.setEquipoB(equipoB);

        return matchRepo.save(nuevo); // 👈 Match ya está en DB, se actualiza con los equipos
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

        // 👇 Nueva línea
        match.setObservaciones(dto.getObservaciones());

        return match;
    }



    private Team crearEquipo (String nombre, Match match) {
        Team team = new Team ();
        team.setNombre (nombre);
        team.setEncuentro (match);
        return team;
    }


    @Override
    @Transactional
    public MatchDetalleDTO cerrarEncuentroActual () {
        Match match = matchRepo.findByEstado (EstadoEncuentro.ACTUAL).orElseThrow (() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "No hay encuentro pendiente"));

        match.setEstado (EstadoEncuentro.FINALIZADO);
        matchRepo.save (match);

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId (match.getId ());

        Map<PlayingPosition, Long> cantidadPorPosicion = participaciones.stream ().collect (Collectors.groupingBy (ParticipationPlayer :: getPosicionDeJuego, Collectors.counting ()));

        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream ().map (ParticipationPlayerMapper :: toDTO).toList ();

        MatchDetalleDTO dto = matchMapper.toDetalleDTO(match, jugadoresDTO);

        dto.setCantidadPorPosicion (cantidadPorPosicion);

        return dto;
    }

    @Override
    @Transactional
    public MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto) {
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        // 1. Guardar estadísticas individuales por jugador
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

        // 2. Calcular goles por equipo desde las participaciones
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId(encuentroId);

        int golesEquipoA = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoA()))
                .mapToInt(ParticipationPlayer::getGolesMarcados)
                .sum();

        int golesEquipoB = participaciones.stream()
                .filter(p -> p.getEquipo() != null && p.getEquipo().equals(match.getEquipoB()))
                .mapToInt(ParticipationPlayer::getGolesMarcados)
                .sum();

        // 3. Actualizar resultado del encuentro y observaciones generales
        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        match.setEstado(EstadoEncuentro.FINALIZADO);
        match.setObservaciones(cierreDto.getObservacionesGenerales());
        matchRepo.save(match);

        // 4. Guardar resultados y observaciones por equipo
        if (match.getEquipoA() != null) {
            match.getEquipoA().setGolesMarcados(golesEquipoA);
            match.getEquipoA().setObservaciones(cierreDto.getObservacionesEquipoA());
            teamRepo.save(match.getEquipoA());
        }

        if (match.getEquipoB() != null) {
            match.getEquipoB().setGolesMarcados(golesEquipoB);
            match.getEquipoB().setObservaciones(cierreDto.getObservacionesEquipoB());
            teamRepo.save(match.getEquipoB());
        }

        // 5. Convertir a DTO detallado para la respuesta
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        MatchDetalleDTO detalle = matchMapper.toDetalleDTO(match, jugadoresDTO);

        // (Opcional) Recalcular cantidad por posición para el DTO
        Map<PlayingPosition, Long> conteo = jugadoresDTO.stream()
                .filter(ParticipationPlayerDTO::isAsistenciaConfirmada)
                .collect(Collectors.groupingBy(ParticipationPlayerDTO::getPosicionDeJuego, Collectors.counting()));
        detalle.setCantidadPorPosicion(conteo);

        return detalle;
    }



    @Transactional
    @Override
    public void guardarEstadisticasDelEncuentro (Long encuentroId, EncuentroCierreDTO dto) {
        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        // Guardar goles (sin cerrar el match)
        match.setGolesEquipoA(dto.getGolesEquipoA());
        match.setGolesEquipoB(dto.getGolesEquipoB());
        matchRepo.save(match);

        // Guardar estadísticas por jugador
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
    @Transactional (readOnly = true)
    public List<JugadorParaRegistroDTO> obtenerJugadoresParaRegistro (Long encuentroId) {
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId (encuentroId);

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .map(JugadorParaRegistroMapper ::toDto)
                .toList();

    }


    @Override
    @Transactional (readOnly = true)
    public MatchDetalleDTO obtenerDetalleDelEncuentro (Long id) {
        Match match = matchRepo.findById (id).orElseThrow (() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId (match.getId ());
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream ().map (ParticipationPlayerMapper :: toDTO).toList ();

        return matchMapper.toDetalleDTO (match, jugadoresDTO);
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
                    dto.setUbicacion(match.getUbicacion());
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
    @Transactional (readOnly = true)
    public List<Match> listarTodosLosEncuentros () {
        return matchRepo.findAll ();
    }

    @Override
    @Transactional
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Match existente = matchRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        if (existente.getEstado() != EstadoEncuentro.ACTUAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "⚠️ Solo se puede editar el encuentro actual.");
        }

        // Campos editables
        existente.setFecha(dto.getFecha());
        existente.setJornada(dto.getJornada());
        existente.setHoraInicio(dto.getHoraInicio());
        existente.setUbicacion(dto.getUbicacion());
        existente.setTipoDeCancha(dto.getTipoDeCancha());
        existente.setDuracion(dto.getDuracion());
        existente.setClima(dto.getClima());

        // Equipos
        if (existente.getEquipoA() != null) {
            existente.getEquipoA().setNombre(dto.getNombreEquipoA());
        }
        if (existente.getEquipoB() != null) {
            existente.getEquipoB().setNombre(dto.getNombreEquipoB());
        }

        return matchRepo.save(existente);
    }


    @Override
    @Transactional
    public void eliminarEncuentro (Long id) {
        if (! matchRepo.existsByEstado (EstadoEncuentro.CANCELADO)) {
            throw new ResponseStatusException (HttpStatus.NOT_FOUND, "No se encontró el encuentro con ID: " + id);
        }
        matchRepo.deleteById (id);
    }

    @Override
    @Transactional
    public Match guardarEncuentro (Match match) {
        return matchRepo.save (match);
    }

}
