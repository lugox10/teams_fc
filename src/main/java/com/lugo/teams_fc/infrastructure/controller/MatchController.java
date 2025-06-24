package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.access.prepost.PreAuthorize;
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

    // ✅ Público: ver o crear el match del día
    @GetMapping("/actual")
    public Match verEncuentroActual() {
        return matchService.obtenerOCrearEncuentroDeHoy();
    }

    // 🔒 Solo admin: crear un nuevo match
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/nuevo")
    public Match crearNuevoEncuentro(@RequestBody MatchDTO dto) {
        return matchService.crearEncuentro(dto);
    }

    // ✅ Público: confirmar participación y asignación automática
    @PostMapping("/confirmar/{userName}")
    public ParticipationPlayerDTO confirmarParticipacion(@PathVariable String userName) {
        teamService.asignarJugadorAlEncuentroDeHoy(userName);

        Match match = matchService.obtenerOCrearEncuentroDeHoy();
        Player jugador = playerRepository.findByUserName(userName)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        for (ParticipationPlayer p : participationRepository.findByJugadorId(jugador.getId())) {
            if (p.getEncuentro().getId().equals(match.getId())) {
                return ParticipationPlayerMapper.toDTO(p);
            }
        }

        throw new RuntimeException("No se pudo registrar la participación");
    }

    // ✅ Público: listar todos los encuentros históricos
    @GetMapping
    public List<Match> listarTodosLosEncuentros() {
        return matchRepository.findAll();
    }

    // ✅ Público: ver participantes de un encuentro específico
    @GetMapping("/{id}/participantes")
    public List<ParticipationPlayerDTO> listarParticipantes(@PathVariable Long id) {
        List<ParticipationPlayer> lista = participationRepository.findByEncuentroId(id);
        return lista.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .collect(Collectors.toList());
    }

    // 🔒 Solo admin: actualizar un match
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

    // 🔒 Solo admin: eliminar un encuentro
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void eliminarEncuentro(@PathVariable Long id) {
        if (!matchRepository.findById(id).isPresent()) {
            throw new RuntimeException("No se encontró el encuentro con ID: " + id);
        }
        matchRepository.deleteById(id);
    }
}
