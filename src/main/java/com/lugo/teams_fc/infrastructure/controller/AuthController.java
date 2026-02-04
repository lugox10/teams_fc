package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.domain.model.RoleType;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.LoginRequestDTO;
import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import com.lugo.teams_fc.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Autenticación", description = "Registro y login de jugadores")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final PlayerServiceImpl playerServiceImpl;

    public AuthController(PasswordEncoder passwordEncoder, AuthenticationManager authManager, JwtUtil jwtUtil, PlayerServiceImpl playerServiceImpl) {
        this.passwordEncoder = passwordEncoder;
        this.authManager = authManager;
        this.jwtUtil = jwtUtil;
        this.playerServiceImpl = playerServiceImpl;
    }

    @Operation(
            summary = "Iniciar sesión",
            description = "Autentica un jugador y devuelve un token JWT",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Login exitoso, token generado",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(example = "{\"token\": \"eyJhbGciOiJIUzI1NiIsIn...\"}"))),
                    @ApiResponse(responseCode = "400", description = "Credenciales inválidas")
            }
    )
    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            log.info(" Intento de login para usuario: {}", request.getUsername());

            var auth = new UsernamePasswordAuthenticationToken(
                    request.getUsername(), request.getPassword());
            authManager.authenticate(auth);

            var player = playerServiceImpl.findByUsernameIgnoreCase(request.getUsername())
                    .orElseThrow(() -> {
                        log.warn(" Usuario no encontrado: {}", request.getUsername());
                        return new RuntimeException("Usuario no encontrado");
                    });

            String token = jwtUtil.generateToken(player.getUserName(), player.getRole().name());
            log.info(" Login exitoso para: {} con rol: {}", player.getUserName(), player.getRole());

            return Map.of("token", token);
        } catch (AuthenticationException e) {
            log.warn("Login fallido para usuario: {} - motivo: {}", request.getUsername(), e.getMessage());
            throw new RuntimeException("Credenciales inválidas");
        }
    }

    @Operation(
            summary = "Registrar nuevo jugador",
            description = "Crea un nuevo jugador con rol USER",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Jugador registrado exitosamente"),
                    @ApiResponse(responseCode = "400", description = "Nombre de usuario ya en uso")
            }
    )


    @PostMapping("/register")
    public PlayerDTO register(@Valid @RequestBody PlayerDTO dto) {
        if (playerServiceImpl.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            throw new RuntimeException("El nombre de usuario ya está en uso");
        }

        var encodedPassword = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode(dto.getPersonalData().getPassword());



        var newPersonalData = new PersonalDataDTO(
                dto.getPersonalData().getDireccion(),
                dto.getPersonalData().getTelefono(),
                dto.getPersonalData().getEmail(),
                encodedPassword,
                dto.getPersonalData().getBarrioResidencia(),
                dto.getPersonalData().getTelefonoEmergencia(),
                dto.getPersonalData().getEdad(),
                dto.getPersonalData().getEps(),
                true,
                LocalDateTime.now()
        );


        var newDto = new PlayerDTO();
        newDto.setUserName(dto.getUserName());
        newDto.setName(dto.getName());
        newDto.setLastName(dto.getLastName());
        newDto.setPhoto(dto.getPhoto());
        newDto.setPlayingPosition(dto.getPlayingPosition());
        newDto.setPersonalData(newPersonalData);
        newDto.setRegistrationDate(LocalDateTime.now());
        newDto.setRole(RoleType.USER);



        return playerServiceImpl.save(newDto);
    }
}
