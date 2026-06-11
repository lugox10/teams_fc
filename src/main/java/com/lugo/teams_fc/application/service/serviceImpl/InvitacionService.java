package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.domain.model.Invitacion;
import com.lugo.teams_fc.domain.repositories.InvitacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvitacionService {

    private final InvitacionRepository invitacionRepository;
    private static final long EXPIRACION_HORAS = 48;

    @Transactional
    public Invitacion crearInvitacion(Long encuentroId) {
        String token = UUID.randomUUID().toString();
        Invitacion invitacion = Invitacion.builder()
                .token(token)
                .encuentroId(encuentroId)
                .fechaExpiracion(LocalDateTime.now().plusHours(EXPIRACION_HORAS))
                .usado(false)
                .build();
        return invitacionRepository.save(invitacion);
    }

    @Transactional(readOnly = true)
    public Optional<Invitacion> validarToken(String token) {
        return invitacionRepository.findByTokenAndUsadoFalseAndFechaExpiracionAfter(token, LocalDateTime.now());
    }

    @Transactional
    public void marcarComoUsado(String token) {
        invitacionRepository.findByTokenAndUsadoFalse(token).ifPresent(invitacion -> {
            invitacion.setUsado(true);
            invitacionRepository.save(invitacion);
        });
    }

    // Busca cualquier invitación por token (sin filtrar por usado o expiración)
    @Transactional(readOnly = true)
    public Optional<Invitacion> findByToken(String token) {
        return invitacionRepository.findByToken(token);
    }
}