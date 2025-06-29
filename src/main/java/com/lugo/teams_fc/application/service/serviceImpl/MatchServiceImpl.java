package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.MatchResumenDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Team;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final ParticipationPlayerRepository participationRepository;
    private final TeamRepository teamRepository;

    public MatchServiceImpl(MatchRepository matchRepository,
                            ParticipationPlayerRepository participationRepository,
                            TeamRepository teamRepository) {
        this.matchRepository = matchRepository;
        this.participationRepository = participationRepository;
        this.teamRepository = teamRepository;
    }


    @Override
    public Optional<Match> obtenerEncuentroDeHoyOProximo () {
        LocalDate hoy = LocalDate.now ();
        return matchRepository.findByFecha (hoy).or (() -> matchRepository.findAll ().stream ().filter (m -> ! m.getFecha ().isBefore (hoy)).sorted ((a, b) -> a.getFecha ().compareTo (b.getFecha ())).findFirst ());
    }

    @Override
    @Transactional (readOnly = true)
    public List<Match> listarTodosLosEncuentros () {
        return matchRepository.findAll ();
    }

    @Override
    @Transactional (readOnly = true)
    public List<MatchResumenDTO> obtenerEncuentrosEntreFechas (LocalDate desde, LocalDate hasta) {
        return matchRepository.findMatchesInWeek (desde, hasta).stream ().map (match -> {
            MatchResumenDTO dto = new MatchResumenDTO ();
            dto.setFecha (match.getFecha ());
            dto.setJornada (match.getJornada ());
            dto.setUbicacion (match.getUbicacion ());
            dto.setEstado (match.getEstado ());
            dto.setJugadoresConfirmados (match.getCantidadJugadoresConfirmados ());
            return dto;
        }).toList ();
    }


    @Override
    @Transactional (readOnly = true)
    public MatchDetalleDTO obtenerDetalleDelEncuentro (Long id) {
        // 1. Buscar el partido por ID
        Match match = matchRepository.findById (id).orElseThrow (() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "Partido no encontrado"));

        // 2. Traer las participaciones confirmadas del partido
        List<ParticipationPlayer> participaciones = participationRepository.findByEncuentroId (match.getId ());

        // 3. Convertir cada participación a su DTO
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream ().map (ParticipationPlayerMapper :: toDTO).toList ();

        // 4. Usar el mapper para armar el DTO completo del partido
        return MatchMapper.toDetalleDTO (match, jugadoresDTO);
    }


    @Transactional
    @Override
    public Match cerrarEncuentroActual () {
        Match encuentro = matchRepository.findByEstado (EstadoEncuentro.PENDIENTE).orElseThrow (() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "No hay encuentro pendiente para cerrar."));

        encuentro.setEstado (EstadoEncuentro.FINALIZADO);
        return matchRepository.save (encuentro);
    }


    @Override
    @Transactional
    public Match crearEncuentro(MatchDTO dto) {
        if (matchRepository.existsByEstado(EstadoEncuentro.PENDIENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un encuentro pendiente.");
        }

        // 1. Crear y guardar el match base
        Match nuevo = matchRepository.save(crearEntidadMatchBase(dto));

        // 2. Crear y guardar los equipos con el match ya persistido
        Team equipoA = teamRepository.save(crearEquipo(dto.getNombreEquipoA(), nuevo));
        Team equipoB = teamRepository.save(crearEquipo(dto.getNombreEquipoB(), nuevo));

        // 3. Asignar los equipos al match
        asignarEquiposAlMatch(nuevo, equipoA, equipoB);

        // 4. Guardar match actualizado con equipos ya asociados
        return matchRepository.save(nuevo);
    }
    private Match crearEntidadMatchBase(MatchDTO dto) {
        Match match = new Match();
        match.setFecha(dto.getFecha());
        match.setJornada(dto.getJornada());
        match.setEstado(EstadoEncuentro.PENDIENTE);
        match.setUbicacion(dto.getUbicacion());
        match.setTipoDeCancha(dto.getTipoDeCancha());
        match.setDuracion(dto.getDuracion());
        match.setClima(dto.getClima());
        return match;
    }
    private Team crearEquipo(String nombre, Match encuentro) {
        Team team = new Team();
        team.setNombre(nombre);
        team.setEncuentro(encuentro);
        return team;
    }
    private void asignarEquiposAlMatch(Match match, Team equipoA, Team equipoB) {
        match.setEquipoA(equipoA);
        match.setEquipoB(equipoB);
    }




    @Override
    @Transactional
    public Match actualizarEncuentro(Long id, MatchDTO dto) {
        Match existente = matchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Encuentro no encontrado"));

        existente.setFecha(dto.getFecha());
        existente.setJornada(dto.getJornada());
        existente.setClima(dto.getClima());
        existente.setUbicacion(dto.getUbicacion());
        existente.setTipoDeCancha(dto.getTipoDeCancha());
        existente.setDuracion(dto.getDuracion());

        // ⚠️ Actualizar nombres de los equipos si existen
        if (existente.getEquipoA() != null) {
            existente.getEquipoA().setNombre(dto.getNombreEquipoA());
        }

        if (existente.getEquipoB() != null) {
            existente.getEquipoB().setNombre(dto.getNombreEquipoB());
        }

        return matchRepository.save(existente);
    }


    @Override
    @Transactional
    public void eliminarEncuentro (Long id) {
        if (! matchRepository.findById (id).isPresent ()) {
            throw new ResponseStatusException (NOT_FOUND, "No se encontró el encuentro con ID: " + id);
        }
        matchRepository.deleteById (id);
    }

    @Transactional
    public Match guardarEncuentro (Match match) {
        return matchRepository.save (match);
    }


}
