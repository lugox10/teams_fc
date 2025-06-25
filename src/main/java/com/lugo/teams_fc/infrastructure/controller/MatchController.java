package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.Team;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/encuentros")
public class MatchController {

    private final MatchService matchService;
    private final TeamService teamService;
    private final PlayerRepository playerRepository;
    private final ParticipationPlayerRepository participationRepository;
    private final MatchRepository matchRepository;

    public MatchController(
            MatchService matchService,
            TeamService teamService,
            PlayerRepository playerRepository,
            ParticipationPlayerRepository participationRepository,
            MatchRepository matchRepository
    ) {
        this.matchService = matchService;
        this.teamService = teamService;
        this.playerRepository = playerRepository;
        this.participationRepository = participationRepository;
        this.matchRepository = matchRepository;
    }

    @GetMapping("/actual")
    public Match verEncuentroActual() {
        return matchService.obtenerOCrearEncuentroDeHoy();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/nuevo")
    public Match crearNuevoEncuentro(@RequestBody MatchDTO dto) {
        return matchService.crearEncuentro(dto);
    }

    @PostMapping("/confirmar")
    public ParticipationPlayerDTO confirmarParticipacion(@AuthenticationPrincipal UserDetails userDetails) {
        String userName = userDetails.getUsername();
        Match match = matchService.obtenerOCrearEncuentroDeHoy();

        Player jugador = playerRepository.findByUserName(userName)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        teamService.asignarJugadorAlEncuentroDeHoy(userName);

        List<ParticipationPlayer> participaciones = participationRepository.findByJugadorId(jugador.getId());

        if (participaciones == null || participaciones.isEmpty()) {
            throw new RuntimeException("No se encontró participación para el jugador");
        }

        for (ParticipationPlayer p : participaciones) {
            if (p.getEncuentro().getId().equals(match.getId())) {
                return ParticipationPlayerMapper.toDTO(p);
            }
        }

        throw new RuntimeException("No se pudo registrar la participación");
    }


    @GetMapping
    public List<Match> listarTodosLosEncuentros() {
        return matchRepository.findAll();
    }

    @GetMapping("/{id}/participantes")
    public List<ParticipationPlayerDTO> listarParticipantes(@PathVariable Long id) {
        List<ParticipationPlayer> lista = participationRepository.findByEncuentroId(id);
        return lista.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Match actualizarEncuentro(@PathVariable Long id, @RequestBody MatchDTO dto) {
        Optional<Match> existente = matchRepository.findById(id);
        if (existente.isPresent()) {
            Match match = existente.get();
            match.setFecha(dto.getFecha());
            match.setJornada(dto.getJornada());
            match.setEstado(dto.getEstado());
            match.setUbicacion(dto.getUbicacion());
            match.setTipoDeCancha(dto.getTipoDeCancha());
            match.setDuracion(dto.getDuracion());
            match.setClima(dto.getClima());
            return matchRepository.save(match);
        } else {
            throw new RuntimeException("Encuentro no encontrado con ID: " + id);
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void eliminarEncuentro(@PathVariable Long id) {
        if (!matchRepository.findById(id).isPresent()) {
            throw new RuntimeException("No se encontró el encuentro con ID: " + id);
        }
        matchRepository.deleteById(id);
    }

    // Nuevo endpoint: Obtener equipo del jugador en el match actual
    @GetMapping("/equipo")
    public Team obtenerEquipoDeJugador(@AuthenticationPrincipal UserDetails userDetails) {
        String userName = userDetails.getUsername();

        Player jugador = playerRepository.findByUserName(userName)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
        Match match = matchService.obtenerOCrearEncuentroDeHoy();
        ParticipationPlayer participacion = teamService.obtenerParticipacionDeJugadorEnMatch(jugador, match);
        return participacion.getEquipo();
    }


    // Nuevo endpoint: Ver equipos del encuentro actual
    @GetMapping("/actual/equipos")
    public List<Team> verEquiposDelEncuentroActual() {
        return matchService.obtenerOCrearEncuentroDeHoy().getEquipos();
    }
}
