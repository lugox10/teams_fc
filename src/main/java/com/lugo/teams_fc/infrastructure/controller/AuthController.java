package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.domain.model.RoleType;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.security.JwtUtil;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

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
    public Map<String, String> login(@RequestBody Map<String, String> credentials) {
        try {
            var auth = new UsernamePasswordAuthenticationToken(
                    credentials.get("username"), credentials.get("password"));
            authManager.authenticate(auth);

            var player = playerService.findAll().stream()
                    .filter(p -> p.userName().equals(credentials.get("username")))
                    .findFirst()
                    .orElseThrow();

            String token = jwtUtil.generateToken(player.userName(), player.role().name());
            return Map.of("token", token);
        } catch (AuthenticationException e) {
            throw new RuntimeException("Credenciales inválidas");
        }
    }

    @PostMapping("/register")
    public PlayerDTO register(@RequestBody PlayerDTO dto) {
        var encodedPassword = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode(dto.personalData().password());

        var newPersonalData = new com.lugo.teams_fc.application.dto.PersonalDataDTO(
                dto.personalData().direccion(),
                dto.personalData().telefono(),
                dto.personalData().email(),
                encodedPassword,
                dto.personalData().barrioResidencia(),
                dto.personalData().contactoEmergencia(),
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
                dto.registrationDate(),
                dto.role() != null ? dto.role() : RoleType.USER
        );

        return playerService.save(newDto);
    }
}
