package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.services.EmailService;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PersonalData;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ForgotPasswordRequestDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ResetPasswordDTO;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordRecoveryService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailServiceImpl;

    @Transactional
    public boolean initiatePasswordRecovery(ForgotPasswordRequestDTO request) {
        Player player = playerRepository.findByPersonalDataEmail(request.getEmail()).orElse(null);

        if (player == null) {
            return true; // Por seguridad
        }

        // Generar token único
        String token = UUID.randomUUID().toString();

        // Actualizar campos de recuperación
        PersonalData personalData = player.getPersonalData();
        personalData.setResetToken(token);
        personalData.setTokenExpiration(LocalDateTime.now().plusHours(24));

        playerRepository.save(player);

        // CORREGIDO: Pasar solo el token, no la URL completa
        emailServiceImpl.sendPasswordResetEmail(request.getEmail(), token);

        return true;
    }

    // AÑADE ESTE MÉTODO QUE FALTA:
    @Transactional
    public boolean resetPassword(ResetPasswordDTO request) {
        // 1. Validar que las contraseñas coincidan
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return false;
        }

        // 2. Buscar usuario por token (asegúrate de que tu repositorio tenga este método)
        Player player = playerRepository.findByPersonalDataResetToken(request.getToken())
                .orElse(null);

        if (player == null) {
            return false;
        }

        PersonalData personalData = player.getPersonalData();

        // 3. Verificar que el token no haya expirado
        if (personalData.getTokenExpiration() == null ||
                personalData.getTokenExpiration().isBefore(LocalDateTime.now())) {
            return false;
        }

        // 4. Actualizar contraseña
        personalData.setPassword(passwordEncoder.encode(request.getNewPassword()));

        // 5. Limpiar token (usado una sola vez)
        personalData.setResetToken(null);
        personalData.setTokenExpiration(null);

        playerRepository.save(player);
        return true;
    }

    // ... resto del código ...
}