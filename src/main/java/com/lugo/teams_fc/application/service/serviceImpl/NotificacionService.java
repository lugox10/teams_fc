package com.lugo.teams_fc.application.service.serviceImpl;


import com.lugo.teams_fc.application.dto.DTOsTeamsFC.DatosNotificacionJugador;
import com.lugo.teams_fc.application.service.services.EmailService;
import com.lugo.teams_fc.domain.model.Match;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final EmailService emailService;

    @Value("${app.base-url:http://localhost:8080/teams-fc}")
    private String baseUrl;

    // ==================== CANCELACIÓN ====================
    @Async
    public void enviarCancelacionEncuentro(Match encuentro, List<DatosNotificacionJugador> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar cancelación del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (DatosNotificacionJugador jugador : destinatarios) {
            try {
                emailService.sendMatchCancelledEmail(
                        jugador.getEmail(),
                        jugador.getUsername(),
                        encuentro
                );
                log.debug("Correo de cancelación enviado a: {}", jugador.getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de cancelación a {}: {}", jugador.getEmail(), e.getMessage());
            }
        }
    }

    // ==================== ACTUALIZACIÓN ====================
    @Async
    public void enviarActualizacionEncuentro(Match encuentro, List<DatosNotificacionJugador> destinatarios, String cambios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar actualización del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (DatosNotificacionJugador jugador : destinatarios) {
            try {
                emailService.sendMatchUpdatedEmail(
                        jugador.getEmail(),
                        jugador.getUsername(),
                        encuentro,
                        cambios
                );
                log.debug("Correo de actualización enviado a: {}", jugador.getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de actualización a {}: {}", jugador.getEmail(), e.getMessage());
            }
        }
    }

    // ==================== INICIO ====================
    @Async
    public void enviarInicioEncuentro(Match encuentro, List<DatosNotificacionJugador> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar inicio del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (DatosNotificacionJugador jugador : destinatarios) {
            try {
                emailService.sendMatchCreatedEmail(
                        jugador.getEmail(),
                        jugador.getUsername(),
                        encuentro
                );
                log.debug("Correo de inicio enviado a: {}", jugador.getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de inicio a {}: {}", jugador.getEmail(), e.getMessage());
            }
        }
    }

    // ==================== FINALIZACIÓN ====================
    @Async
    public void enviarFinalizacionEncuentro(Match encuentro, List<DatosNotificacionJugador> destinatarios, String resultado) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar finalización del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (DatosNotificacionJugador jugador : destinatarios) {
            try {
                emailService.sendMatchFinishedEmail(
                        jugador.getEmail(),
                        jugador.getUsername(),
                        encuentro,
                        resultado
                );
                log.debug("Correo de finalización enviado a: {}", jugador.getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de finalización a {}: {}", jugador.getEmail(), e.getMessage());
            }
        }
    }

    // ==================== INVITACIÓN NUEVO ENCUENTRO ====================
    @Async
    public void enviarInvitacionNuevoEncuentro(Match encuentro, List<DatosNotificacionJugador> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para el encuentro ID: {}", encuentro.getId());
            return;
        }

        for (DatosNotificacionJugador jugador : destinatarios) {
            try {
                emailService.sendMatchCreatedEmail(
                        jugador.getEmail(),
                        jugador.getUsername(),
                        encuentro
                );
                log.debug("Correo de invitación enviado a: {}", jugador.getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo a {}: {}", jugador.getEmail(), e.getMessage());
            }
        }
    }
}