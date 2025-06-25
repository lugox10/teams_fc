package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.Match;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/encuentros")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    // 🟢 Público: Ver encuentro de hoy
    @GetMapping("/actual")
    public Match verEncuentroActual() {
        return matchService.obtenerEncuentroDeHoy()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aún no hay un encuentro programado para hoy"));
    }

    // 🛡️ Solo Admin: Crear nuevo encuentro para una fecha elegida
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/actual")
    public Match crearNuevoEncuentro(@RequestBody MatchDTO dto) {
        return matchService.crearEncuentro(dto);
    }
//revizar este metod ojo
    // 🛡️ Solo Admin: Cerrar el encuentro actual
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/actual/cerrar")
    public Match cerrarEncuentroActual() {
        return matchService.cerrarEncuentroDeHoy();
    }

    // ✅ Extra: Todos los encuentros
    @GetMapping
    public List<Match> listarTodosLosEncuentros() {
        return matchService.obtenerTodosLosEncuentros();
    }

    // ✅ Extra: Actualizar cualquier encuentro por ID
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Match actualizarEncuentro(@PathVariable Long id, @RequestBody MatchDTO dto) {
        return matchService.actualizarEncuentro(id, dto);
    }

    // ✅ Extra: Eliminar encuentro por ID
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEncuentro(@PathVariable Long id) {
        matchService.eliminarEncuentro(id);
    }
}
