package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@Tag(name = "Jugadores (admin)", description = "Operaciones disponibles solo para ADMIN")
@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class PlayerAdminController {

    private final PlayerService playerService;

    public PlayerAdminController(PlayerService playerService) {
        this.playerService = playerService;
    }

    // ✅ Funciona correctamente
    @Operation(summary = "Listar todos los jugadores", description = "Devuelve todos los jugadores registrados")
    @GetMapping("/allPlayers")
    public List<PlayerDTO> obtenerTodosLosJugadores() {
        return playerService.findAll();
    }

    // ✅ Funciona correctamente
    @Operation(summary = "Eliminar jugador", description = "Elimina un jugador por ID")
    @DeleteMapping("/players/delete/{id}")
    public ResponseEntity<?> deletePlayer(@PathVariable Long id) {
        playerService.delete(id);
        return ResponseEntity.ok("Jugador eliminado con éxito");
    }

    // ⚠️ No está funcionando aún — revisar update() en servicio
    @Operation(summary = "Actualizar jugador por ID", description = "Actualiza un jugador dado su ID")
    @PutMapping("/{id}")
    public PlayerDTO actualizarJugador(@PathVariable Long id, @Valid @RequestBody PlayerDTO dto) {
        return playerService.update(id, dto);
    }

    // ⚠️ No está funcionando aún — revisar findById()
    @Operation(summary = "Buscar jugador por ID", description = "Devuelve un jugador según su ID")
    @GetMapping("/{id}")
    public Optional<PlayerDTO> obtenerJugadorPorId(@PathVariable Long id) {
        return playerService.findById(id);
    }

    // ⚠️ No está funcionando aún — revisar lógica de búsqueda
    @Operation(summary = "Buscar jugadores por nombre o username", description = "Busca jugadores que coincidan con la consulta")
    @GetMapping("/username")
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String consulta) {
        return playerService.searchByUsernameOrName(consulta);
    }
}
