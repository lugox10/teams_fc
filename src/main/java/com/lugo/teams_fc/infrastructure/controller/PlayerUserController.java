package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PlayerEditProfileDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Tag(name = "Jugadores (usuario)", description = "Acciones disponibles para jugadores autenticados")
@RestController
@RequestMapping("/user")
@PreAuthorize("hasRole('USER')")
public class PlayerUserController {

    private final PlayerServiceImpl playerServiceImpl;

    public PlayerUserController(PlayerServiceImpl playerServiceImpl) {
        this.playerServiceImpl = playerServiceImpl;
    }

    // 🔹 Obtener perfil propio
    @Operation(summary = "Ver perfil propio", description = "Devuelve los datos del jugador actualmente autenticado")
    @GetMapping("/verPerfilPropio")
    public PlayerDTO obtenerPerfilPropio(@AuthenticationPrincipal UserDetails userDetails) {
        return playerServiceImpl.findByUsernameIgnoreCase(userDetails.getUsername())
                .map(com.lugo.teams_fc.application.mapper.PlayerMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
    }

    // 🔹 Actualizar perfil propio (todo: datos + email + password si lo desea)
    @Operation(summary = "Actualizar perfil", description = "Actualiza el perfil completo del jugador autenticado")
    @PutMapping("/actualizarPerfilPropio")
    public ResponseEntity<PlayerDTO> actualizarPerfilPropio(
            @Valid @RequestBody PlayerEditProfileDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {

        playerServiceImpl.actualizarPerfilCompleto(userDetails.getUsername(), dto, null);
        PlayerDTO actualizado = playerServiceImpl.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(actualizado);
    }

    @Operation(summary = "Actualizar perfil con foto", description = "Actualiza todos los datos del jugador junto con su foto en un solo request")
    @PutMapping(value = "/actualizarPerfilCompleto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PlayerDTO> actualizarPerfilCompletoConFoto(
            @RequestPart("dto") @Valid PlayerEditProfileDTO dto,
            @RequestPart(value = "nuevaFoto", required = false) MultipartFile nuevaFoto,
            @AuthenticationPrincipal UserDetails userDetails) {

        playerServiceImpl.actualizarPerfilCompleto(userDetails.getUsername(), dto, nuevaFoto);
        PlayerDTO actualizado = playerServiceImpl.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(actualizado);
    }


    // 🔹 Subir foto de perfil
    @Operation(summary = "Subir foto de perfil", description = "Guarda una nueva foto de perfil del jugador")
    @PostMapping("/subirFoto")
    public ResponseEntity<String> subirFotoDePerfil(
            @RequestParam("archivo") @NotNull MultipartFile archivo,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            String username = userDetails.getUsername();
            String nombreArchivo = playerServiceImpl.guardarFotoJugador(username, archivo);
            return ResponseEntity.ok("📸 Foto subida correctamente: " + nombreArchivo);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("❌ Error al guardar la foto: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body("⚠️ " + e.getMessage());
        }
    }

    // 🔹 Buscar jugadores
    @Operation(summary = "Buscar jugadores", description = "Busca jugadores por nombre, apellido o username (mínimo 2 caracteres)")
    @GetMapping("/buscar")
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String query) {
        if (query == null || query.trim().length() < 2) {
            throw new IllegalArgumentException("La búsqueda debe tener al menos 2 caracteres.");
        }
        return playerServiceImpl.searchByUsernameOrNameOrLastName(query.trim());
    }
}
