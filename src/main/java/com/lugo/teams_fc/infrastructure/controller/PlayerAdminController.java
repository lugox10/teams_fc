package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class PlayerAdminController {

    private final PlayerService playerService;

    public PlayerAdminController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/allPlayers")//si funciona
    public List<PlayerDTO> obtenerTodosLosJugadores() {
        return playerService.findAll();
    }

    @DeleteMapping("/players/delete/{id}")//ok funcional
    public ResponseEntity<?> deletePlayer(@PathVariable Long id) {
        playerService.delete (id);
        return ResponseEntity.ok("Jugador eliminado con éxito");
    }


    @PutMapping("/{id}")//no sirve emplear el mismo metodo del player user
    public PlayerDTO actualizarJugador(@PathVariable Long id, @Valid @RequestBody PlayerDTO dto) {
        return playerService.update(id, dto);
    }

    @GetMapping("/{id}")//no sirve emplear el mismo de user
    public Optional<PlayerDTO> obtenerJugadorPorId(@PathVariable Long id) {
        return playerService.findById(id);
    }

    @GetMapping("/username")//no sirve
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String consulta) {
        return playerService.searchByUsernameOrName(consulta);
    }
    //necesito arreglar el llamado de los servivios necesito un implements
}