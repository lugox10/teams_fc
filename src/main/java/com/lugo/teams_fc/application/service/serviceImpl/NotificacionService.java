package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.EmailService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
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

    private final EmailService emailService;   // Inyectamos el servicio de email
    private final PlayerRepository playerRepository;

    @Value("${app.base-url:http://localhost:8080/teams-fc}")
    private String baseUrl;




    // ==================== CANCELACIÓN ====================
    @Async
    public void enviarCancelacionEncuentro(Match encuentro, List<Player> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar cancelación del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (Player jugador : destinatarios) {
            try {
                emailService.sendMatchCancelledEmail(
                        jugador.getPersonalData().getEmail(),
                        jugador.getUserName(),
                        encuentro
                );
                log.debug("Correo de cancelación enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de cancelación a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }

    // ==================== ACTUALIZACIÓN ====================
    @Async
    public void enviarActualizacionEncuentro(Match encuentro, List<Player> destinatarios, String cambios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar actualización del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (Player jugador : destinatarios) {
            try {
                emailService.sendMatchUpdatedEmail(
                        jugador.getPersonalData().getEmail(),
                        jugador.getUserName(),
                        encuentro,
                        cambios
                );
                log.debug("Correo de actualización enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de actualización a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }

    // ==================== INICIO ====================
    @Async
    public void enviarInicioEncuentro(Match encuentro, List<Player> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar inicio del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (Player jugador : destinatarios) {
            try {
                emailService.sendMatchCreatedEmail( // Ojo: aquí debería ser sendMatchStartedEmail si existiera
                        jugador.getPersonalData().getEmail(),
                        jugador.getUserName(),
                        encuentro
                );
                // Nota: En EmailServiceImpl no tenemos un método específico para "inicio",
                // podrías crear uno o reutilizar el de creación con otro asunto.
                // Por ahora lo dejamos como sendMatchCreatedEmail, pero quizás quieras ajustarlo.
                log.debug("Correo de inicio enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de inicio a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }

    // ==================== FINALIZACIÓN ====================
    @Async
    public void enviarFinalizacionEncuentro(Match encuentro, List<Player> destinatarios, String resultado) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar finalización del encuentro ID: {}", encuentro.getId());
            return;
        }

        for (Player jugador : destinatarios) {
            try {
                emailService.sendMatchFinishedEmail(
                        jugador.getPersonalData().getEmail(),
                        jugador.getUserName(),
                        encuentro,
                        resultado
                );
                log.debug("Correo de finalización enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo de finalización a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }
    @Async
    public void enviarInvitacionNuevoEncuentro(Match encuentro, List<Player> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para el encuentro ID: {}", encuentro.getId());
            return;
        }

        String asunto = String.format("⚽ Nuevo partido en Teams FC: %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        for (Player jugador : destinatarios) {
            try {
                emailService.sendMatchCreatedEmail(
                        jugador.getPersonalData().getEmail(),
                        jugador.getUserName(),
                        encuentro
                );
                log.debug("Correo de invitación enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (Exception e) {
                log.error("Error enviando correo a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }
}