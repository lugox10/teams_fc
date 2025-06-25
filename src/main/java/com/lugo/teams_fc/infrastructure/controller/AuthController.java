package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.domain.model.RoleType;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.LoginRequest;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerService;
import com.lugo.teams_fc.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final PlayerService playerService;

    public AuthController(AuthenticationManager authManager, JwtUtil jwtUtil, PlayerService playerService) {
        this.authManager = authManager;
        this.jwtUtil = jwtUtil;
        this.playerService = playerService;
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody LoginRequest request) {
        try {
            var auth = new UsernamePasswordAuthenticationToken(
                    request.username(), request.password());
            authManager.authenticate(auth);

            var player = playerService.findAll().stream()
                    .filter(p -> p.userName().equals(request.username()))
                    .findFirst()
                    .orElseThrow();

            String token = jwtUtil.generateToken(player.userName(), player.role().name());
            return Map.of("token", token);
        } catch (AuthenticationException e) {
            throw new RuntimeException("Credenciales inválidas");
        }
    }


    @PostMapping("/register")
    public PlayerDTO register(@Valid @RequestBody PlayerDTO dto) {
        if (playerService.findAll().stream()
                .anyMatch(p -> p.userName().equals(dto.userName()))) {
            throw new RuntimeException("El nombre de usuario ya está en uso");
        }
        var encodedPassword = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode(dto.personalData().password());

        var newPersonalData = new com.lugo.teams_fc.application.dto.PersonalDataDTO(
                dto.personalData().direccion(),
                dto.personalData().telefono(),
                dto.personalData().email(),
                encodedPassword,
                dto.personalData().barrioResidencia(),
                dto.personalData().telefonoEmergencia(),
                dto.personalData().edad(),
                dto.personalData().eps()
        );

        var newDto = new PlayerDTO(
                null,
                dto.userName(),
                dto.name(),
                dto.lastName(),
                dto.photo(),
                dto.playingPosition(),
                newPersonalData,
                LocalDateTime.now(),
                RoleType.USER
        );

        return playerService.save(newDto);
    }
}
