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

    //ok
    @GetMapping("/perfil")
    public PlayerDTO obtenerPerfilPropio(@AuthenticationPrincipal UserDetails userDetails) {
        return playerService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
    }
//funciona ok
    @PutMapping("/actualizarPerfilPropio")
    public PlayerDTO actualizarPerfilPropio(
            @Valid @RequestBody PlayerDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {

        String usernameFromToken = userDetails.getUsername();

        // Buscar al jugador por username (el del token, no el del body)
        Optional<PlayerDTO> jugador = playerService.findByUsername(usernameFromToken);

        if (jugador.isEmpty()) {
            throw new RuntimeException("Jugador no encontrado");
        }

        PlayerDTO actual = jugador.get();

        // Validar que el username del body no fue modificado
        if (!dto.userName().equalsIgnoreCase(actual.userName())) {
            throw new RuntimeException("No puedes cambiar tu nombre de usuario");
        }
        if (dto.personalData().password() != null && !dto.personalData().password().isBlank()) {
            throw new RuntimeException("No puedes actualizar la contraseña desde este endpoint");
        }
        // Crear un nuevo DTO con los campos originales que no deben cambiar
        PlayerDTO dtoSeguro = new PlayerDTO(
                actual.id(),                           // mantener ID original
                actual.userName(),                     // asegurar username
                dto.name(),                            // permitir cambiar el nombre
                dto.lastName(),
                dto.photo(),
                dto.playingPosition(),
                dto.personalData(),
                actual.registrationDate(),             // no permitir cambiar fecha
                actual.role()                          // no permitir cambiar rol
        );

        return playerService.update(actual.id(), dtoSeguro);
    }

//ok
    @GetMapping("/buscar")
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String query) {
        if (query == null || query.trim().length() < 2) {
            throw new IllegalArgumentException("La búsqueda debe tener al menos 2 caracteres.");
        }
        return playerService.searchByUsernameOrName(query.trim());
    }
}
