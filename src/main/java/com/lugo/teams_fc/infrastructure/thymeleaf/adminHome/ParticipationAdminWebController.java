package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.TeamsAdminDTO;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.serviceImpl.ParticipationServiceImpl;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.model.Team;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.TeamRepository;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/web/adminHome/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ParticipationAdminWebController {

    private final ParticipationPlayerRepository participationRepo;
    private final MatchRepository matchRepo;
    private final TeamRepository teamRepo;
    private final ParticipationServiceImpl participationService; // impl con métodos admin

    /**
     * Mantener la transacción abierta para evitar problemas de proxies Lazy (no Session).
     */
    @GetMapping("/match/{id}/teams/edit")
    @Operation(summary = "Vista edición equipos - Admin", description = "Muestra UI para editar equipos (drag&drop / acciones).")
    @Transactional(readOnly = true)
    public String editarEquiposView(@PathVariable("id") Long matchId, Model model) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new EntityNotFoundException("Encuentro no encontrado"));

        TeamsAdminDTO teams = participationService.obtenerEquiposPorEncuentro(matchId);

        // todas las participaciones (no canceladas)
        List<ParticipationPlayer> todosEnt = participationRepo.findByEncuentroId(matchId)
                .stream()
                .filter(p -> !Boolean.TRUE.equals(p.isCancelada()))
                .collect(Collectors.toList());

        // mapeo a DTOs dentro de la transacción
        List<ParticipationPlayerDTO> jugadoresDTO = todosEnt.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .collect(Collectors.toList());

        // pool sin equipo
        List<ParticipationPlayerDTO> jugadoresSinEquipo = jugadoresDTO.stream()
                .filter(p -> p.getEquipoId() == null)
                .collect(Collectors.toList());

        // conteos
        int countA = teams.getEquipoA() != null ? teams.getEquipoA().size() : 0;
        int countB = teams.getEquipoB() != null ? teams.getEquipoB().size() : 0;
        int cuposA = Math.max(0, 9 - countA);
        int cuposB = Math.max(0, 9 - countB);

        // equipos (entidades) para selects
        List<Team> teamsAll = teamRepo.findByEncuentroId(matchId);

        model.addAttribute("match", match);
        model.addAttribute("teamsAdmin", teams);
        model.addAttribute("jugadores", jugadoresDTO);
        model.addAttribute("jugadoresSinEquipo", jugadoresSinEquipo);
        model.addAttribute("equipos", teamsAll);

        model.addAttribute("countA", countA);
        model.addAttribute("countB", countB);
        model.addAttribute("cuposA", cuposA);
        model.addAttribute("cuposB", cuposB);

        int totalRegistrados = jugadoresDTO.size();
        long confirmadosAsistencia = todosEnt.stream().filter(ParticipationPlayer::isAsistenciaConfirmada).count();
        model.addAttribute("countTotalRegistrados", totalRegistrados);
        model.addAttribute("countConfirmadosPorAsistencia", confirmadosAsistencia);
        model.addAttribute("percentConfirmed", totalRegistrados == 0 ? 0 : (confirmadosAsistencia * 100 / totalRegistrados));

        return "admin/match-teams-edit";
    }

    // formulario clásico (POST) para compatibilidad sin JS
    @PostMapping("/participaciones/{participationId}/change-team")
    public String cambiarEquipoForm(@PathVariable Long participationId,
                                    @RequestParam("nuevoEquipoId") Long nuevoEquipoId,
                                    RedirectAttributes redirect) {
        participationService.cambiarEquipo(participationId, nuevoEquipoId);
        redirect.addFlashAttribute("success", "Equipo actualizado");
        ParticipationPlayer p = participationRepo.findById(participationId).orElse(null);
        Long matchId = p != null && p.getEncuentro() != null ? p.getEncuentro().getId() : null;
        return "redirect:/web/adminHome/admin/match/" + (matchId != null ? matchId : "current") + "/teams/edit";
    }

    @PostMapping("/participaciones/{participationId}/change-position")
    public String cambiarPosicionForm(@PathVariable Long participationId,
                                      @RequestParam("nuevaPosicion") String nuevaPosicion,
                                      RedirectAttributes redirect) {
        participationService.cambiarPosicion(participationId, nuevaPosicion);
        redirect.addFlashAttribute("success", "Posición actualizada");
        ParticipationPlayer p = participationRepo.findById(participationId).orElse(null);
        Long matchId = p != null && p.getEncuentro() != null ? p.getEncuentro().getId() : null;
        return "redirect:/web/adminHome/admin/match/" + (matchId != null ? matchId : "current") + "/teams/edit";
    }

    @PostMapping("/participaciones/{participationId}/remove")
    public String quitarJugadorForm(@PathVariable Long participationId,
                                    RedirectAttributes redirect) {
        participationService.quitarJugador(participationId);
        redirect.addFlashAttribute("success", "Jugador removido del encuentro");
        ParticipationPlayer p = participationRepo.findById(participationId).orElse(null);
        Long matchId = p != null && p.getEncuentro() != null ? p.getEncuentro().getId() : null;
        return "redirect:/web/adminHome/admin/match/" + (matchId != null ? matchId : "current") + "/teams/edit";
    }

    // --- Endpoints AJAX/JSON para drag & drop / fetch ---
    @PutMapping(value = "/api/participaciones/{participationId}/change-team", produces = "application/json")
    @ResponseBody
    public ParticipationPlayerDTO cambiarEquipoAjax(@PathVariable Long participationId,
                                                    @RequestParam("nuevoEquipoId") Long nuevoEquipoId) {
        return participationService.cambiarEquipo(participationId, nuevoEquipoId);
    }

    @PutMapping(value = "/api/participaciones/{participationId}/change-position", produces = "application/json")
    @ResponseBody
    public ParticipationPlayerDTO cambiarPosicionAjax(@PathVariable Long participationId,
                                                      @RequestParam("nuevaPosicion") String nuevaPosicion) {
        return participationService.cambiarPosicion(participationId, nuevaPosicion);
    }

    @DeleteMapping(value = "/api/participaciones/{participationId}", produces = "application/json")
    @ResponseBody
    public void quitarJugadorAjax(@PathVariable Long participationId) {
        participationService.quitarJugador(participationId);
    }
}
