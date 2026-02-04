package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.mapper.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataMatchRepository;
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

    private final DataMatchRepository dataMatchRepo;

    public MatchServiceImpl(
            MatchRepository matchRepo,
            ParticipationPlayerRepository participationRepo,
            TeamRepository teamRepo,
            PlayerStatsRepository statsRepo,
            TeamMapper teamMapper,
            MatchMapper matchMapper, DataMatchRepository dataMatchRepo
    ) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
        this.teamRepo = teamRepo;
        this.statsRepo = statsRepo;
        this.teamMapper = teamMapper;
        this.matchMapper = matchMapper;
        this.dataMatchRepo = dataMatchRepo;
    }


    @Override
    @Transactional(readOnly = true)
    public SeeCurrentMeetingDTO verEncuentroActual() {
        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay encuentro pendiente"));

        List<ParticipationPlayer> confirmados = participationRepo.findByEncuentroIdAndCanceladaFalse(match.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();

        // mapear participaciones
        List<ParticipationPlayerDTO> jugadoresDTO = confirmados.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        // agrupar por equipoId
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

    private Team crearEquipo(String nombre, String observacionesTeam, Match match) {
        Team team = new Team();
        team.setNombre(Optional.ofNullable(nombre).orElse("Equipo"));
        team.setEncuentro(match);
        team.setTotalGolesMarcados(0);
        team.setObservacionesTeam(Optional.ofNullable(observacionesTeam).orElse(""));
        return team;
    }



    @Override
    @Transactional(readOnly = true)
    public MatchDetalleDTO cerrarEncuentroActual() {

        Match match = matchRepo.findByEstado(EstadoEncuentro.ACTUAL)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No hay encuentro activo"));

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


    @Transactional
    private void actualizarParticipacionesYStats(Long encuentroId, List<RegistroEstadisticasPorUsernameDTO> estadisticas) {
        if (estadisticas == null) return;

        estadisticas.forEach(stat -> {
            ParticipationPlayer p = participationRepo
                    .findByEncuentroIdAndJugador_UserName(encuentroId, stat.getUserName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Participación no encontrada: " + stat.getUserName()));

            int prevGoles = p.getGolesMarcados() == null ? 0 : p.getGolesMarcados();
            int prevAsis  = p.getAsistencias()   == null ? 0 : p.getAsistencias();

            int newGoles = stat.getGoles() == null ? 0 : stat.getGoles();
            int newAsis  = stat.getAsistencias() == null ? 0 : stat.getAsistencias();

            int deltaGoles = newGoles - prevGoles;
            int deltaAsis  = newAsis - prevAsis;

            // actualizar participation
            p.setGolesMarcados(newGoles);
            p.setAsistencias(newAsis);
            participationRepo.save(p);

            // aplicar delta a estadísticas globales del jugador (si existe registro global)
            statsRepo.findByJugadorId(p.getJugador().getId()).ifPresent(gs -> {
                gs.setTotalGoles(gs.getTotalGoles() + deltaGoles);
                gs.setTotalAsistencias(gs.getTotalAsistencias() + deltaAsis);
                statsRepo.save(gs);
            });
        });
    }

    @Override
    @Transactional
    public MatchDetalleDTO cerrarYRegistrarEstadisticas(Long encuentroId, EncuentroCierreDTO cierreDto) {

        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        // 🔒 candado
        if (match.getEstado() == EstadoEncuentro.FINALIZADO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El encuentro ya fue cerrado"
            );
        }

        // 1️⃣ actualizar participaciones y stats (goles, asistencias, etc)
        actualizarParticipacionesYStats(encuentroId, cierreDto.getEstadisticas());

        // 2️⃣ recalcular goles por equipo (fuente de verdad)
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

        // 3️⃣ definir resultado del encuentro
        if (golesEquipoA > golesEquipoB) {
            match.getEquipoA().setResultado(ResultadoEquipo.GANO);
            match.getEquipoB().setResultado(ResultadoEquipo.PERDIO); // futuro: PERDIO
        } else if (golesEquipoB > golesEquipoA) {
            match.getEquipoB().setResultado(ResultadoEquipo.GANO);
            match.getEquipoA().setResultado(ResultadoEquipo.PERDIO);
        } else {
            match.getEquipoA().setResultado(ResultadoEquipo.EMPATE);
            match.getEquipoB().setResultado(ResultadoEquipo.EMPATE);
        }

        // 4️⃣ cerrar encuentro
        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        match.setObservaciones(cierreDto.getObservacionesGenerales());
        match.setEstado(EstadoEncuentro.FINALIZADO);
        matchRepo.save(match);

        // 5️⃣ reflejar en teams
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

        // ✅ 6️⃣ PARCHE CLAVE: actualizar stats por resultado
        actualizarStatsResultadoJugadores(match);

        // 7️⃣ construir DTO respuesta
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


    // --- guardar parcial: persistir sin cerrar el match (mantener modal sin cambiar estado) ---
    @Transactional
    @Override
    public void guardarEstadisticasDelEncuentro(Long encuentroId, EncuentroCierreDTO dto) {

        Match match = matchRepo.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        // 1️⃣ actualizar goles por jugador + stats globales (delta)
        actualizarParticipacionesYStats(encuentroId, dto.getEstadisticas());

        // 2️⃣ recalcular goles por equipo DESDE participaciones (fuente de verdad)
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

        // 3️⃣ persistir en match
        match.setGolesEquipoA(golesEquipoA);
        match.setGolesEquipoB(golesEquipoB);
        matchRepo.save(match);

        // 4️⃣ opcional pero recomendado: reflejar en Team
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

            statsRepo.findByJugadorId(p.getJugador().getId())
                    .ifPresent(stats -> {

                        if (resultado == ResultadoEquipo.GANO) {
                            stats.setPartidosGanados(stats.getPartidosGanados() + 1);
                        } else if (resultado == ResultadoEquipo.EMPATE) {
                            stats.setPartidosEmpatados(stats.getPartidosEmpatados() + 1);
                        }
                    });
        }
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
    public Optional<Match> obtenerPorId(Long matchId) {
        return matchRepo.findById(matchId);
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

    @Override
    @Transactional(readOnly = true)
    public List<TeamDTO> obtenerEquiposDelEncuentroActualConJugadores() {
        SeeCurrentMeetingDTO encuentroActual = verEncuentroActual();
        return encuentroActual.getEquipos();
    }



    @Transactional(readOnly = true)
    @Override
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechas(LocalDate desde, LocalDate hasta) {
        // Buscar matches en repo (tu método existente findMatchesInWeek)
        List<Match> matches = matchRepo.findMatchesInWeek(desde, hasta);

        // Mapear cada match a MatchResumenDTO con estadisticas calculadas al vuelo (null-safe)
        return matches.stream()
                .map(match -> {
                    MatchResumenDTO dto = new MatchResumenDTO();
                    dto.setId(match.getId());
                    dto.setFecha(match.getFecha());
                    dto.setJornada(match.getJornada());
                    dto.setEstado(match.getEstado());
                    dto.setJugadoresConfirmados(Optional.ofNullable(match.getCantidadJugadoresConfirmados()).orElse(0));
                    dto.setGolesEquipoA(Optional.ofNullable(match.getGolesEquipoA()).orElse(0));
                    dto.setGolesEquipoB(Optional.ofNullable(match.getGolesEquipoB()).orElse(0));

                    // Estadísticas (puede costar si hay muchos matches, pero útil para "resumen rápido")
                    dto.setEstadisticas(calcularEstadisticas(match.getId()));

                    // Mapear equipo A/B a TeamDTO (si existe), si no crear placeholder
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
                })
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public MatchStatsDTO calcularEstadisticas(Long matchId) {
        // obtenemos participaciones (no canceladas)
        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        // Totales (null-safe)
        int totalGoles = participaciones.stream()
                .mapToInt(p -> Optional.ofNullable(p.getGolesMarcados()).orElse(0))
                .sum();
        int totalAsistencias = participaciones.stream()
                .mapToInt(p -> Optional.ofNullable(p.getAsistencias()).orElse(0))
                .sum();

        // Map de username -> nombre legible (usamos el mapper para intentar obtener nombre completo)
        List<ParticipationPlayerDTO> dtoList = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        Map<String, String> usernameToNombre = dtoList.stream()
                .filter(d -> d.getUserName() != null)
                .collect(Collectors.toMap(
                        ParticipationPlayerDTO::getUserName,
                        d -> Optional.ofNullable(d.getNombreJugador()).filter(s -> !s.isBlank()).orElse(d.getUserName()),
                        (a, b) -> a // si hay duplicados, mantener el primero
                ));

        // Conteo de goles por userName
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

        // Conteo de asistencias por userName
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

    @Transactional(readOnly = true)
    @Override
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechasConParticipaciones(LocalDate desde, LocalDate hasta) {
        List<Match> matches = dataMatchRepo.findBetweenDatesWithParticipations(desde, hasta);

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
            final String goleadorKey = goleadorOpt.get().getKey(); // final local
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
            final String asistidorKey = asistidorOpt.get().getKey(); // final local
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



}
