package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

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

    @Operation(
            summary = "Ver perfil propio",
            description = "Devuelve los datos del jugador actualmente autenticado",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Perfil obtenido correctamente"),
                    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
            }
    )
    @GetMapping("/verPerfilPropio")//ok
    public PlayerDTO obtenerPerfilPropio(@AuthenticationPrincipal UserDetails userDetails) {
        return playerServiceImpl.findByUsernameIgnoreCase(userDetails.getUsername())
                .map(com.lugo.teams_fc.application.mapper.PlayerMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
    }

    @Operation(
            summary = "Actualizar perfil propio",
            description = "Actualiza los datos personales del jugador autenticado (excepto username y contraseña)",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Perfil actualizado correctamente"),
                    @ApiResponse(responseCode = "400", description = "Datos inválidos"),
                    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
            }
    )
    @PutMapping("/actualizarPerfilPropio")//OK PERO FALTAN COSITAS COMO LA DEL PASSwor
    public PlayerDTO actualizarPerfilPropio(
            @Valid @RequestBody PlayerDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {

        var actual = playerServiceImpl.findByUsernameIgnoreCase(userDetails.getUsername())
                .map(com.lugo.teams_fc.application.mapper.PlayerMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));

        if (!dto.getUserName().equalsIgnoreCase(actual.getUserName())) {
            throw new RuntimeException("❌ No puedes cambiar tu nombre de usuario");
        }
        //MUY IMPORTANTE EN ESTE METDO DEBO CREAR EL DTO PARA LA CONTRASEÑA NUEVA Y EN CASO DE OLVIDO, Y QUE NO SE PUEDA EDITAR LA FECHA DE REGISTRO

        PlayerDTO dtoSeguro = new PlayerDTO();
        dtoSeguro.setId(actual.getId());
        dtoSeguro.setUserName(actual.getUserName());
        dtoSeguro.setName(dto.getName());
        dtoSeguro.setLastName(dto.getLastName());
        dtoSeguro.setPhoto(dto.getPhoto());
        dtoSeguro.setPlayingPosition(dto.getPlayingPosition());
        dtoSeguro.setPersonalData(dto.getPersonalData());
        dtoSeguro.setRegistrationDate(actual.getRegistrationDate());
        dtoSeguro.setRole(actual.getRole());

        return playerServiceImpl.update(actual.getId(), dtoSeguro);
    }

    @Operation(
            summary = "Buscar jugadores",
            description = "Busca jugadores por nombre, apellido o username (mínimo 2 caracteres)",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Búsqueda exitosa"),
                    @ApiResponse(responseCode = "400", description = "Consulta demasiado corta")
            }
    )
    @GetMapping("/buscar")//no sirve tengo que organizarlo desde raiz
    public List<PlayerDTO> buscarJugadores(@RequestParam("q") String query) {
        if (query == null || query.trim().length() < 2) {
            throw new IllegalArgumentException("La búsqueda debe tener al menos 2 caracteres.");
        }
        return playerServiceImpl.searchByUsernameOrName(query.trim());
    }
}
