package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchResumenDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.services.MatchService;

import com.lugo.teams_fc.domain.model.Match;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/matches")
@RequiredArgsConstructor
@Tag(name = "Encuentros")
public class MatchController {

    private final MatchService matchService;

    // =======================
    // 📦 USUARIO NORMAL (ROLE_USER)
    // =======================

    @GetMapping("/verEncuentroActual")
    public ResponseEntity<SeeCurrentMeetingDTO> verEncuentroActual() {
        SeeCurrentMeetingDTO dto = matchService.verEncuentroActual();
        return ResponseEntity.ok(dto);
    }

    // =======================
    // 🛡️ ADMINISTRADOR (ROLE_ADMIN)
    // =======================

    @PostMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Match> crearEncuentro(@Valid @RequestBody MatchDTO dto) {
        Match creado = matchService.crearEncuentro(dto);
        return ResponseEntity.ok(creado);
    }

    @PutMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Match> actualizarEncuentro(@PathVariable Long id, @Valid @RequestBody MatchDTO dto) {
        Match actualizado = matchService.actualizarEncuentro(id, dto);
        return ResponseEntity.ok(actualizado);
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarEncuentro(@PathVariable Long id) {
        matchService.eliminarEncuentro(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/cerrar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MatchDetalleDTO> cerrarEncuentro() {
        MatchDetalleDTO cerrado = matchService.cerrarEncuentroActual();
        return ResponseEntity.ok(cerrado);
    }

    @GetMapping("/admin/detalle/{id}")
    @PreAuthorize("hasRole('ADMIN')")//este detalle deberia ser visible para todos despues arreglarlo
    public ResponseEntity<MatchDetalleDTO> obtenerDetalle(@PathVariable Long id) {
        MatchDetalleDTO dto = matchService.obtenerDetalleDelEncuentro(id);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/admin/entre-fechas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MatchResumenDTO>> obtenerEntreFechas(
            @RequestParam("desde") LocalDate desde,
            @RequestParam("hasta") LocalDate hasta
    ) {
        List<MatchResumenDTO> lista = matchService.obtenerEncuentrosEntreFechas(desde, hasta);
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/admin/todos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Match>> listarTodos() {
        List<Match> lista = matchService.listarTodosLosEncuentros();
        return ResponseEntity.ok(lista);
    }
}
