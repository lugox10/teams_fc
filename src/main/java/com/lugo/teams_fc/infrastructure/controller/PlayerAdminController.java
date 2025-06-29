package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

    private final PlayerServiceImpl playerServiceImpl;

    public PlayerAdminController(PlayerServiceImpl playerServiceImpl) {
        this.playerServiceImpl = playerServiceImpl;
    }

    // ✅ Funciona correctamente
    @Operation(summary = "Listar todos los jugadores", description = "Devuelve todos los jugadores registrados")
    @GetMapping("/allPlayers")
    public List<PlayerDTO> obtenerTodosLosJugadores() {
        return playerServiceImpl.findAll();
    }

    // ✅ Funciona correctamente
    @Operation(summary = "Eliminar jugador", description = "Elimina un jugador por ID")
    @DeleteMapping("/players/delete/{id}")
    public ResponseEntity<?> eliminarJugador(@PathVariable Long id) {
        playerServiceImpl.delete(id);
        return ResponseEntity.ok("Jugador eliminado con éxito");
    }

    // ⚠️ No está funcionando aún — revisar update() en servicio
    @Operation(summary = "Actualizar jugador por ID", description = "Actualiza un jugador dado su ID")
    @PutMapping("/{id}")
    public PlayerDTO actualizarJugador(@PathVariable Long id, @Valid @RequestBody PlayerDTO dto) {
        return playerServiceImpl.update(id, dto);
    }

    // ⚠️ No está funcionando aún — revisar findById()
    @Operation(summary = "Buscar jugador por ID", description = "Devuelve un jugador según su ID")
    @GetMapping("/{id}")
    public Optional<PlayerDTO> obtenerJugadorPorId(@PathVariable Long id) {
        return playerServiceImpl.findById(id);
    }

    // ⚠️ No está funcionando aún — revisar lógica de búsqueda
    @Operation(summary = "Buscar jugadores por nombre o username", description = "Busca jugadores que coincidan con la consulta")
    @GetMapping("/username")
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String consulta) {
        return playerServiceImpl.searchByUsernameOrName(consulta);
    }
}
