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

    // ==================== NUEVOS MÉTODOS PARA NOTIFICACIONES DE PARTIDOS ====================

    @Async
    public void enviarCancelacionEncuentro(Match encuentro, List<Player> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            log.warn("No hay destinatarios para notificar cancelación del encuentro ID: {}", encuentro.getId());
            return;
        }

        String asunto = String.format("❌ Partido cancelado: %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        String contenido = construirContenidoCancelacion(encuentro);

        enviarCorreos(destinatarios, asunto, contenido);
    }

    @Async
    public void enviarActualizacionEncuentro(Match encuentro, List<Player> destinatarios, String cambios) {
        if (destinatarios == null || destinatarios.isEmpty()) return;

        String asunto = String.format("🔄 Partido actualizado: %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        String contenido = construirContenidoActualizacion(encuentro, cambios);
        enviarCorreos(destinatarios, asunto, contenido);
    }

    @Async
    public void enviarInicioEncuentro(Match encuentro, List<Player> destinatarios) {
        if (destinatarios == null || destinatarios.isEmpty()) return;

        String asunto = String.format("⚽ ¡El partido ya está en curso! %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        String contenido = construirContenidoInicio(encuentro);
        enviarCorreos(destinatarios, asunto, contenido);
    }

    @Async
    public void enviarFinalizacionEncuentro(Match encuentro, List<Player> destinatarios, String resultado) {
        if (destinatarios == null || destinatarios.isEmpty()) return;

        String asunto = String.format("🏁 Partido finalizado: %s vs %s - %s",
                encuentro.getEquipoA().getNombre(),
                encuentro.getEquipoB().getNombre(),
                encuentro.getJornada());

        String contenido = construirContenidoFinalizacion(encuentro, resultado);
        enviarCorreos(destinatarios, asunto, contenido);
    }

    // Método privado auxiliar para enviar correos a una lista (evita repetir código)
    private void enviarCorreos(List<Player> destinatarios, String asunto, String contenidoHtml) {
        for (Player jugador : destinatarios) {
            try {
                MimeMessage mensaje = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
                helper.setTo(jugador.getPersonalData().getEmail());
                helper.setSubject(asunto);
                helper.setText(contenidoHtml, true);
                mailSender.send(mensaje);
                log.debug("Correo enviado a: {}", jugador.getPersonalData().getEmail());
            } catch (MessagingException e) {
                log.error("Error enviando correo a {}: {}", jugador.getPersonalData().getEmail(), e.getMessage());
            }
        }
    }

    // Métodos para construir contenido HTML (puedes personalizarlos a tu gusto)
    private String construirContenidoCancelacion(Match encuentro) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='font-family: Arial;'>" +
                "<h2 style='color: #d9534f;'>❌ Partido cancelado</h2>" +
                "<p>Lamentamos informarte que el siguiente partido ha sido <strong>cancelado</strong>:</p>" +
                "<ul>" +
                "<li><strong>Jornada:</strong> " + encuentro.getJornada() + "</li>" +
                "<li><strong>Fecha:</strong> " + encuentro.getFecha() + "</li>" +
                "<li><strong>Hora:</strong> " + encuentro.getHoraInicio() + "</li>" +
                "<li><strong>Ubicación:</strong> " + encuentro.getUbicacion() + "</li>" +
                "<li><strong>Equipos:</strong> " + encuentro.getEquipoA().getNombre() + " vs " + encuentro.getEquipoB().getNombre() + "</li>" +
                "</ul>" +
                "<p>Si tenías planes para este partido, por favor contacta al administrador de la liga.</p>" +
                "<hr><p>Equipo Teams FC</p></body></html>";
    }

    private String construirContenidoActualizacion(Match encuentro, String cambios) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='font-family: Arial;'>" +
                "<h2 style='color: #f0ad4e;'>🔄 Partido actualizado</h2>" +
                "<p>Se han realizado los siguientes cambios en el partido:</p>" +
                "<p><em>" + cambios + "</em></p>" +
                "<p><strong>Información actualizada del partido:</strong></p>" +
                "<ul>" +
                "<li><strong>Jornada:</strong> " + encuentro.getJornada() + "</li>" +
                "<li><strong>Fecha:</strong> " + encuentro.getFecha() + "</li>" +
                "<li><strong>Hora:</strong> " + encuentro.getHoraInicio() + "</li>" +
                "<li><strong>Ubicación:</strong> " + encuentro.getUbicacion() + "</li>" +
                "<li><strong>Equipos:</strong> " + encuentro.getEquipoA().getNombre() + " vs " + encuentro.getEquipoB().getNombre() + "</li>" +
                "</ul>" +
                "<p>Revisa la aplicación para más detalles.</p>" +
                "<hr><p>Equipo Teams FC</p></body></html>";
    }

    private String construirContenidoInicio(Match encuentro) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='font-family: Arial;'>" +
                "<h2 style='color: #5cb85c;'>⚽ ¡El partido ha comenzado!</h2>" +
                "<p>El partido ya está en <strong>curso</strong>. A continuación los detalles:</p>" +
                "<ul>" +
                "<li><strong>Jornada:</strong> " + encuentro.getJornada() + "</li>" +
                "<li><strong>Fecha:</strong> " + encuentro.getFecha() + "</li>" +
                "<li><strong>Hora:</strong> " + encuentro.getHoraInicio() + "</li>" +
                "<li><strong>Ubicación:</strong> " + encuentro.getUbicacion() + "</li>" +
                "<li><strong>Equipos:</strong> " + encuentro.getEquipoA().getNombre() + " vs " + encuentro.getEquipoB().getNombre() + "</li>" +
                "</ul>" +
                "<p>Puedes seguir las estadísticas en vivo desde la aplicación.</p>" +
                "<hr><p>Equipo Teams FC</p></body></html>";
    }

    private String construirContenidoFinalizacion(Match encuentro, String resultado) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='font-family: Arial;'>" +
                "<h2 style='color: #292b2c;'>🏁 Partido finalizado</h2>" +
                "<p>El partido ha terminado. Aquí tienes el resultado:</p>" +
                "<h3 style='text-align: center; font-size: 2rem;'>" + resultado + "</h3>" +
                "<p><strong>Equipo A:</strong> " + encuentro.getEquipoA().getNombre() + "</p>" +
                "<p><strong>Equipo B:</strong> " + encuentro.getEquipoB().getNombre() + "</p>" +
                "<p>Puedes ver las estadísticas detalladas en la aplicación.</p>" +
                "<hr><p>Equipo Teams FC</p></body></html>";
    }
}