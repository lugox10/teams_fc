package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/user")
@PreAuthorize("hasRole('USER')")
public class PlayerUserController {

    private final PlayerService playerService;

    public PlayerUserController(PlayerService playerService) {
        this.playerService = playerService;
    }

    // Ver su propio perfil
    @GetMapping("/profile/{username}")
    public PlayerDTO getOwnProfile(@PathVariable String username) {
        Optional<PlayerDTO> playerOpt = playerService.findByUsername(username);
        if (playerOpt.isPresent()) {
            return playerOpt.get();
        } else {
            throw new RuntimeException("Jugador no encontrado");
        }
    }

    // Actualizar su propio perfil
    @PutMapping("/{id}")
    public PlayerDTO updateOwnProfile(@PathVariable Long id, @Valid @RequestBody PlayerDTO dto) {
        return playerService.update(id, dto);
    }

    // Buscar otros jugadores por nombre o username
    @GetMapping("/search")
    public List<PlayerDTO> searchPlayers(@RequestParam("q") String query) {
        return playerService.searchByUsernameOrName(query);
    }
}
