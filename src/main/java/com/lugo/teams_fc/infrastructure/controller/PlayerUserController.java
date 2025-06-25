package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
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

    @GetMapping("/profile")
    public PlayerDTO getOwnProfile(@AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails.getUsername();

        return playerService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
    }


    @PutMapping("/{id}")
    public PlayerDTO updateOwnProfile(
            @PathVariable Long id,
            @Valid @RequestBody PlayerDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {

        String usernameFromToken = userDetails.getUsername();

        Optional<PlayerDTO> jugador = playerService.findById(id);

        // Validar si el jugador existe
        if (!jugador.isPresent()) {
            throw new RuntimeException("Jugador no encontrado con ID: " + id);
        }

        // Validar que el username que viene del token coincida con el del jugador
        if (!jugador.get().userName().equals(usernameFromToken)) {
            throw new RuntimeException("No tienes permisos para actualizar este perfil");
        }

        return playerService.update(id, dto);
    }




    // Buscar otros jugadores por nombre o username
    @GetMapping("/search")
    public List<PlayerDTO> searchPlayers(@RequestParam("q") String query) {
        return playerService.searchByUsernameOrName(query);
    }
}
