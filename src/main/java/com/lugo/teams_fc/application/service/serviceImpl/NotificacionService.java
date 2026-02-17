package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final JavaMailSender mailSender;
    private final PlayerRepository playerRepository;

    @Value("${app.base-url:http://localhost:8080/teams-fc}")
    private String baseUrl;

    @Async
    public void enviarInvitacionNuevoEncuentro(Match encuentro, boolean aTodos, List<Long> jugadoresSeleccionados) {
        List<Player> destinatarios;

        if (aTodos) {
            destinatarios = playerRepository.findAll();
            log.info("Enviando notificaciones a TODOS los jugadores ({}) para el encuentro ID: {}", destinatarios.size(), encuentro.getId());
        } else {
            destinatarios = playerRepository.findAllById(jugadoresSeleccionados);
            log.info("Enviando notificaciones a {} jugadores seleccionados para el encuentro ID: {}", destinatarios.size(), encuentro.getId());
        }

        if (destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para las notificaciones del encuentro ID: {}", encuentro.getId());
            return;
        }

        String asunto = String.format("Nuevo partido en Teams FC: %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        String contenido = construirContenidoCorreo(encuentro);

        for (Player jugador : destinatarios) {
            try {
                MimeMessage mensaje = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
                helper.setTo(jugador.getPersonalData().getEmail());
                helper.setSubject(asunto);
                helper.setText(contenido, true);
                mailSender.send(mensaje);
                log.debug("Correo enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (MessagingException e) {
                log.error("Error enviando correo a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }

    private String construirContenidoCorreo(Match encuentro) {
        String urlInicio = baseUrl + "/";  // Apunta a la raíz de la app

        return "<!DOCTYPE html>" +
                "<html>" +
                "<head><meta charset='UTF-8'></head>" +
                "<body style='font-family: Arial, sans-serif;'>" +
                "<h2 style='color: #2c3e50;'>¡Nuevo partido en Teams FC!</h2>" +
                "<p><strong>Fecha:</strong> " + encuentro.getFecha() + "</p>" +
                "<p><strong>Hora:</strong> " + encuentro.getHoraInicio() + "</p>" +
                "<p><strong>Ubicación:</strong> " + encuentro.getUbicacion() + "</p>" +
                "<p><strong>Equipos:</strong> " + encuentro.getEquipoA().getNombre() + " vs " + encuentro.getEquipoB().getNombre() + "</p>" +
                (encuentro.getObservaciones() != null && !encuentro.getObservaciones().isBlank() ?
                        "<p><strong>Observaciones:</strong> " + encuentro.getObservaciones() + "</p>" : "") +
                "<p><strong>Duración:</strong> " + encuentro.getDuracion() + " minutos</p>" +
                "<p><strong>Tipo de cancha:</strong> " + (encuentro.getTipoDeCancha() != null ? encuentro.getTipoDeCancha() : "No especificada") + "</p>" +
                "<p><a href='" + urlInicio + "' style='display: inline-block; padding: 10px 20px; background-color: #3498db; color: white; text-decoration: none; border-radius: 5px;'>Ir al inicio de la app</a></p>" +
                "<hr>" +
                "<p style='color: #7f8c8d;'>Equipo Teams FC</p>" +
                "</body>" +
                "</html>";
    }
}