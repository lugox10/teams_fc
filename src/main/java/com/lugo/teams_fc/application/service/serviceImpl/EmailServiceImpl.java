package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.services.EmailService;
import com.lugo.teams_fc.domain.model.Match;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private static final String SENDER_EMAIL = "noreply@teams-fc.com";
    private static final String SENDER_NAME = "TEAMS FC";

    private final JavaMailSender mailSender;

    @Value("${app.base-url:http://localhost:8080/teams-fc}")
    private String baseUrl;

    @Value("${spring.mail.username:#{null}}")
    private String emailUsername;

    @Value("${spring.mail.password}")
    private String emailPassword;

    @Value("${app.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${app.email.html-enabled:true}")
    private boolean htmlEnabled;

    // =========================================================================
    // MÉTODOS PÚBLICOS (IMPLEMENTACIÓN DE INTERFAZ)
    // =========================================================================

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String resetToken) {
        String resetLink = baseUrl.replaceAll("/$", "") + "/web/auth/reset-password?token=" + resetToken;
        logPasswordResetInfo(toEmail, resetLink);

        if (!emailEnabled) {
            log.warn("Email deshabilitado. Enlace para {}: {}", toEmail, resetLink);
            return;
        }

        try {
            if (htmlEnabled) {
                String subject = "🔐 Recuperación de Contraseña - Teams FC";
                String content = createHtmlEmailContent(resetLink);
                sendRawSmtpEmail(toEmail, subject, content);
            } else {
                sendPlainTextResetEmail(toEmail, resetLink);
            }
            log.info("✅ Email de recuperación enviado a: {}", toEmail);
        } catch (Exception e) {
            log.error("❌ Error enviando email de recuperación a {}: {}", toEmail, e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void enviarCredenciales(String destinatario, String usuario, String password) {
        log.info("\n╔══════════════════════════════════════════════════════╗\n" +
                        "║      📧 CREDENCIALES DE NUEVO ADMINISTRADOR          ║\n" +
                        "╠══════════════════════════════════════════════════════╣\n" +
                        "║ Para: {}\n║ Usuario: {}\n║ Contraseña: {}\n" +
                        "╚══════════════════════════════════════════════════════╝",
                destinatario, usuario, password);

        if (!emailEnabled) {
            log.warn("Email deshabilitado.");
            return;
        }

        try {
            if (htmlEnabled) {
                enviarCredencialesHtml(destinatario, usuario, password);
            } else {
                enviarCredencialesTextoPlano(destinatario, usuario, password);
            }
            log.info("✅ Credenciales enviadas a: {}", destinatario);
        } catch (Exception e) {
            log.error("❌ Error enviando credenciales a {}: {}", destinatario, e.getMessage(), e);
        }
    }

    @Override
    public void sendTestEmail(String toEmail) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(SENDER_EMAIL);
            message.setTo(toEmail);
            message.setSubject("✅ Prueba de Email - Teams FC");
            message.setText(String.format("""
                ¡Hola!
                
                Este es un email de prueba desde Teams FC.
                Si recibes este mensaje, la configuración de email funciona correctamente.
                
                Configuración actual:
                - Servidor SMTP: Configurado
                - Usuario: %s
                - Base URL: %s
                
                Saludos,
                Equipo de Desarrollo
                """, emailUsername != null ? emailUsername : "No configurado", baseUrl));
            mailSender.send(message);
            log.info("✅ Email de prueba enviado a: {}", toEmail);
        } catch (Exception e) {
            log.error("❌ Error enviando email de prueba: {}", e.getMessage(), e);
        }
    }

    // -------------------------------------------------------------------------
    // NOTIFICACIONES DE ENCUENTROS
    // -------------------------------------------------------------------------

    @Override
    @Async
    public void sendMatchCreatedEmail(String to, String userName, Match match) {
        log.info("Enviando notificación de nuevo encuentro a {}", to);
        if (!emailEnabled) return;
        try {
            if (htmlEnabled) {
                sendHtmlMatchCreatedEmail(to, userName, match);
            } else {
                sendPlainTextMatchCreatedEmail(to, userName, match);
            }
            log.info("✅ Notificación de nuevo encuentro enviada a {}", to);
        } catch (Exception e) {
            log.error("❌ Error enviando notificación de nuevo encuentro a {}: {}", to, e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void sendMatchUpdatedEmail(String to, String userName, Match match, String cambios) {
        log.info("Enviando notificación de actualización de encuentro a {}", to);
        if (!emailEnabled) return;
        try {
            if (htmlEnabled) {
                sendHtmlMatchUpdatedEmail(to, userName, match, cambios);
            } else {
                sendPlainTextMatchUpdatedEmail(to, userName, match, cambios);
            }
            log.info("✅ Notificación de actualización enviada a {}", to);
        } catch (Exception e) {
            log.error("❌ Error enviando notificación de actualización a {}: {}", to, e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void sendMatchCancelledEmail(String to, String userName, Match match) {
        log.info("Enviando notificación de cancelación de encuentro a {}", to);
        if (!emailEnabled) return;
        try {
            if (htmlEnabled) {
                sendHtmlMatchCancelledEmail(to, userName, match);
            } else {
                sendPlainTextMatchCancelledEmail(to, userName, match);
            }
            log.info("✅ Notificación de cancelación enviada a {}", to);
        } catch (Exception e) {
            log.error("❌ Error enviando notificación de cancelación a {}: {}", to, e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void sendMatchFinishedEmail(String to, String userName, Match match, String resultado) {
        log.info("Enviando notificación de finalización de encuentro a {}", to);
        if (!emailEnabled) return;
        try {
            if (htmlEnabled) {
                sendHtmlMatchFinishedEmail(to, userName, match, resultado);
            } else {
                sendPlainTextMatchFinishedEmail(to, userName, match, resultado);
            }
            log.info("✅ Notificación de finalización enviada a {}", to);
        } catch (Exception e) {
            log.error("❌ Error enviando notificación de finalización a {}: {}", to, e.getMessage(), e);
        }
    }

    // =========================================================================
    // NUEVO MÉTODO DE ENVÍO RAW (ESTILO CURL)
    // =========================================================================

    public void sendRawSmtpEmail(String toEmail, String subject, String htmlContent) {
        Transport transport = null;
        try {
            log.info("🚀🚀🚀 ENVIANDO CORREO RAW (JavaMail directo) a {}", toEmail);

            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp-relay.brevo.com");
            props.put("mail.smtp.port", "2525");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.from", SENDER_EMAIL);
            props.put("mail.smtp.auth.mechanisms", "PLAIN LOGIN");

            Session session = Session.getInstance(props, new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(emailUsername, emailPassword);
                }
            });

            session.setDebug(true);
            session.setDebugOut(System.out);

            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(SENDER_EMAIL));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(toEmail));
            message.setSubject(subject);
            message.setContent(htmlContent, "text/html; charset=UTF-8");
            message.saveChanges();

            transport = session.getTransport("smtp");
            transport.connect("smtp-relay.brevo.com", 2525, emailUsername, emailPassword);
            transport.sendMessage(message, message.getAllRecipients());

            log.info("✅ Correo raw enviado a: {}", toEmail);
        } catch (MessagingException e) {
            log.error("❌ Error en envío raw a {}: {}", toEmail, e.getMessage(), e);
            throw new RuntimeException("Error enviando correo raw", e);
        } finally {
            if (transport != null) {
                try { transport.close(); } catch (MessagingException ignored) {}
            }
        }
    }

    // =========================================================================
    // MÉTODOS PRIVADOS AUXILIARES
    // =========================================================================

    private void logPasswordResetInfo(String toEmail, String resetLink) {
        log.info("\n╔══════════════════════════════════════════════════════╗\n" +
                        "║                🔐 RECUPERACIÓN DE CONTRASEÑA         ║\n" +
                        "╠══════════════════════════════════════════════════════╣\n" +
                        "║ Para: {}\n║ Enlace: {}\n║ Tiempo: {}\n" +
                        "╚══════════════════════════════════════════════════════╝",
                toEmail, resetLink, java.time.LocalDateTime.now());
    }

    // -------------------------------------------------------------------------
    // Métodos de envío HTML (con JavaMailSender, para el resto de notificaciones)
    // -------------------------------------------------------------------------

    private void sendHtmlEmail(String to, String subject, String htmlContent) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
        helper.setFrom(SENDER_EMAIL);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        mailSender.send(message);
    }

    private void enviarCredencialesHtml(String destinatario, String usuario, String password) throws MessagingException {
        String subject = "Bienvenido a Teams FC - Tus credenciales de administrador";
        String content = String.format("""
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <style>
                body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                .header { background-color: #007bff; color: white; padding: 20px; text-align: center; }
                .content { padding: 30px; background-color: #f9f9f9; }
                .credenciales { background-color: #e9ecef; padding: 15px; border-radius: 5px; 
                               font-family: monospace; margin: 20px 0; }
                .footer { margin-top: 30px; padding-top: 20px; border-top: 1px solid #ddd; 
                         color: #666; font-size: 14px; }
            </style>
        </head>
        <body>
            <div class="container">
                <div class="header"><h1>Teams FC</h1></div>
                <div class="content">
                    <h2>Has sido registrado como administrador</h2>
                    <p>Un administrador de Teams FC te ha asignado el rol de administrador en la liga.</p>
                    <div class="credenciales">
                        <p><strong>Usuario:</strong> %s</p>
                        <p><strong>Contraseña temporal:</strong> %s</p>
                    </div>
                    <p>Puedes iniciar sesión en: <a href="%s">%s</a></p>
                    <p><strong>⚠️ Por seguridad, cambia tu contraseña después del primer inicio de sesión.</strong></p>
                    <p>Si tienes alguna duda, contacta al administrador que te registró.</p>
                </div>
                <div class="footer">
                    <p>© 2026 Teams FC. Todos los derechos reservados.</p>
                    <p>Este es un email automático, por favor no respondas.</p>
                </div>
            </div>
        </body>
        </html>
        """, usuario, password, baseUrl, baseUrl);
        sendRawSmtpEmail(destinatario, subject, content);
    }

    private void enviarCredencialesTextoPlano(String destinatario, String usuario, String password) {
        String subject = "Bienvenido a Teams FC - Tus credenciales de administrador";
        String text = String.format(
                """
                HAS SIDO REGISTRADO COMO ADMINISTRADOR EN TEAMS FC
                ==================================================
                
                Usuario: %s
                Contraseña temporal: %s
                
                Puedes iniciar sesión en: %s
                
                ⚠️ Por seguridad, cambia tu contraseña después del primer inicio de sesión.
                
                Saludos,
                Equipo Teams FC
                """,
                usuario, password, baseUrl
        );
        String htmlContent = text.replace("\n", "<br>");
        sendRawSmtpEmail(destinatario, subject, htmlContent);
    }

    // =========================================================================
    // NOTIFICACIONES HTML DE ENCUENTROS (todas usan sendRawSmtpEmail)
    // =========================================================================

    private void sendHtmlMatchCreatedEmail(String to, String userName, Match match) throws MessagingException {
        String subject = "⚽ Nuevo encuentro programado - Teams FC";
        String matchUrl = baseUrl.replaceAll("/$", "") + "/web/player/match/" + match.getId();
        String content = String.format("""
    <!DOCTYPE html>
    <html>
    <head>
        <style>
            body { font-family: Arial, sans-serif; }
            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
            .header { background-color: #28a745; color: white; padding: 20px; text-align: center; }
            .content { padding: 20px; background-color: #f9f9f9; }
            .details { background-color: #e9ecef; padding: 15px; border-radius: 5px; margin: 15px 0; }
            .button { display: inline-block; padding: 12px 24px; background-color: #28a745; 
                     color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
            .footer { margin-top: 30px; color: #666; font-size: 14px; }
        </style>
    </head>
    <body>
        <div class="container">
            <div class="header"><h2>⚽ Nuevo Encuentro</h2></div>
            <div class="content">
                <p>Hola <strong>%s</strong>,</p>
                <p>Se ha programado un nuevo encuentro en tu liga:</p>
                <div class="details">
                    <p><strong>Jornada:</strong> %s</p>
                    <p><strong>Fecha:</strong> %s</p>
                    <p><strong>Hora:</strong> %s</p>
                    <p><strong>Ubicación:</strong> %s</p>
                    <p><strong>Equipos:</strong> %s vs %s</p>
                </div>
                <p>Confirma tu asistencia y consulta los detalles en la plataforma.</p>
                <p style="text-align: center;">
                    <a href="%s" class="button">Ver Encuentro</a>
                </p>
            </div>
            <div class="footer">
                <p>Este es un mensaje automático, por favor no respondas.</p>
            </div>
        </div>
    </body>
    </html>
    """,
                userName,
                match.getJornada(),
                match.getFecha().toString(),
                match.getHoraInicio().toString(),
                match.getUbicacion(),
                match.getEquipoA().getNombre(),
                match.getEquipoB().getNombre(),
                matchUrl
        );
        sendRawSmtpEmail(to, subject, content);
    }

    /**
     * Envía correo de actualización con asunto dinámico según los cambios.
     */
    private void sendHtmlMatchUpdatedEmail(String to, String userName, Match match, String cambios) throws MessagingException {
        String subject = generateUpdateSubject(cambios);
        String matchUrl = baseUrl.replaceAll("/$", "") + "/web/player/match/" + match.getId();
        String content = String.format("""
    <!DOCTYPE html>
    <html>
    <head>
        <style>
            body { font-family: Arial, sans-serif; }
            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
            .header { background-color: #ffc107; color: #333; padding: 20px; text-align: center; }
            .content { padding: 20px; background-color: #f9f9f9; }
            .changes { background-color: #fff3cd; border: 1px solid #ffeeba; padding: 15px; border-radius: 5px; margin: 15px 0; }
            .button { display: inline-block; padding: 12px 24px; background-color: #ffc107; 
                     color: #333; text-decoration: none; border-radius: 5px; margin: 20px 0; }
            .footer { margin-top: 30px; color: #666; font-size: 14px; }
        </style>
    </head>
    <body>
        <div class="container">
            <div class="header"><h2>✏️ Encuentro Actualizado</h2></div>
            <div class="content">
                <p>Hola <strong>%s</strong>,</p>
                <p>El encuentro <strong>%s</strong> ha sido modificado.</p>
                <div class="changes">
                    <p><strong>Cambios realizados:</strong></p>
                    <p>%s</p>
                </div>
                <p>Revisa los nuevos detalles en la plataforma.</p>
                <p style="text-align: center;">
                    <a href="%s" class="button">Ver Encuentro Actualizado</a>
                </p>
            </div>
            <div class="footer">
                <p>Este es un mensaje automático, por favor no respondas.</p>
            </div>
        </div>
    </body>
    </html>
    """,
                userName,
                match.getJornada(),
                cambios,
                matchUrl
        );
        sendRawSmtpEmail(to, subject, content);
    }

    /**
     * Genera un asunto específico según el tipo de cambio detectado.
     */
    private String generateUpdateSubject(String cambios) {
        if (cambios == null || cambios.isEmpty()) {
            return "✏️ Encuentro actualizado - Teams FC";
        }
        if (cambios.contains("📅 Fecha:")) {
            return "📅 Cambio de fecha - Teams FC";
        } else if (cambios.contains("⏰ Hora:")) {
            return "⏰ Cambio de hora - Teams FC";
        } else if (cambios.contains("📍 Ubicación:")) {
            return "📍 Cambio de ubicación - Teams FC";
        } else if (cambios.contains("📌 Jornada:")) {
            return "📌 Cambio de jornada - Teams FC";
        } else if (cambios.contains("🏟️ Tipo de cancha:")) {
            return "🏟️ Cambio de cancha - Teams FC";
        } else if (cambios.contains("⏱️ Duración:")) {
            return "⏱️ Cambio de duración - Teams FC";
        } else if (cambios.contains("📝 Observaciones:")) {
            return "📝 Cambio de observaciones - Teams FC";
        } else {
            return "✏️ Encuentro actualizado - Teams FC";
        }
    }

    private void sendHtmlMatchCancelledEmail(String to, String userName, Match match) throws MessagingException {
        String subject = "❌ Encuentro cancelado - Teams FC";
        String homeUrl = baseUrl.replaceAll("/$", "") + "/web/player/home";
        String content = String.format("""
    <!DOCTYPE html>
    <html>
    <head>
        <style>
            body { font-family: Arial, sans-serif; }
            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
            .header { background-color: #dc3545; color: white; padding: 20px; text-align: center; }
            .content { padding: 20px; background-color: #f9f9f9; }
            .details { background-color: #f8d7da; border: 1px solid #f5c6cb; padding: 15px; border-radius: 5px; margin: 15px 0; }
            .footer { margin-top: 30px; color: #666; font-size: 14px; }
        </style>
    </head>
    <body>
        <div class="container">
            <div class="header"><h2>❌ Encuentro Cancelado</h2></div>
            <div class="content">
                <p>Hola <strong>%s</strong>,</p>
                <p>Lamentamos informarte que el siguiente encuentro ha sido <strong>cancelado</strong>:</p>
                <div class="details">
                    <p><strong>Jornada:</strong> %s</p>
                    <p><strong>Fecha:</strong> %s</p>
                    <p><strong>Hora:</strong> %s</p>
                    <p><strong>Ubicación:</strong> %s</p>
                    <p><strong>Equipos:</strong> %s vs %s</p>
                </div>
                <p>Ante cualquier duda, contacta al administrador de la liga.</p>
                <p><a href="%s">Ir a Teams FC</a></p>
            </div>
            <div class="footer">
                <p>Este es un mensaje automático.</p>
            </div>
        </div>
    </body>
    </html>
    """,
                userName,
                match.getJornada(),
                match.getFecha().toString(),
                match.getHoraInicio().toString(),
                match.getUbicacion(),
                match.getEquipoA().getNombre(),
                match.getEquipoB().getNombre(),
                homeUrl
        );
        sendRawSmtpEmail(to, subject, content);
    }

    private void sendHtmlMatchFinishedEmail(String to, String userName, Match match, String resultado) throws MessagingException {
        String subject = "🏁 Resultado final - Teams FC";
        String matchUrl = baseUrl.replaceAll("/$", "") + "/web/player/match/" + match.getId();

        // Obtener nombres de equipos (evitar null)
        String equipoANombre = match.getEquipoA() != null ? match.getEquipoA().getNombre() : "Equipo A";
        String equipoBNombre = match.getEquipoB() != null ? match.getEquipoB().getNombre() : "Equipo B";

        // Construir el título con los nombres
        String tituloResultado = equipoANombre + " " + resultado + " " + equipoBNombre;

        String content = String.format("""
    <!DOCTYPE html>
    <html>
    <head>
        <style>
            body { font-family: Arial, sans-serif; }
            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
            .header { background-color: #17a2b8; color: white; padding: 20px; text-align: center; }
            .content { padding: 20px; background-color: #f9f9f9; }
            .result { background-color: #d1ecf1; border: 1px solid #bee5eb; padding: 15px; border-radius: 5px; margin: 15px 0; font-size: 1.2em; }
            .button { display: inline-block; padding: 12px 24px; background-color: #17a2b8; 
                     color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
            .footer { margin-top: 30px; color: #666; font-size: 14px; }
        </style>
    </head>
    <body>
        <div class="container">
            <div class="header"><h2>🏁 Resultado Final</h2></div>
            <div class="content">
                <p>Hola <strong>%s</strong>,</p>
                <p>El encuentro <strong>%s</strong> ha finalizado con el siguiente resultado:</p>
                <div class="result">
                    <h3 style="text-align: center;">%s</h3>
                </div>
                <p>Puedes ver las estadísticas completas en la plataforma.</p>
                <p style="text-align: center;">
                    <a href="%s" class="button">Ver Detalles del Partido</a>
                </p>
            </div>
            <div class="footer">
                <p>Este es un mensaje automático.</p>
            </div>
        </div>
    </body>
    </html>
    """,
                userName,
                match.getJornada(),
                tituloResultado,
                matchUrl
        );
        sendRawSmtpEmail(to, subject, content);
    }

    // -------------------------------------------------------------------------
    // Métodos de envío en texto plano (se mantienen para compatibilidad)
    // -------------------------------------------------------------------------

    private void sendPlainTextEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(SENDER_EMAIL);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    private void sendPlainTextResetEmail(String toEmail, String resetLink) {
        String subject = "Recuperación de Contraseña - Teams FC";
        String text = createPlainTextEmailContent(resetLink);
        sendPlainTextEmail(toEmail, subject, text);
    }

    private void sendPlainTextMatchCreatedEmail(String to, String userName, Match match) {
        String subject = "⚽ Nuevo encuentro programado - Teams FC";
        String text = String.format(
                "Hola %s,\n\nSe ha programado un nuevo encuentro:\nJornada: %s\nFecha: %s\nHora: %s\nUbicación: %s\nEquipos: %s vs %s\n\nPuedes confirmar tu asistencia desde la plataforma.\n\n%s",
                userName, match.getJornada(), match.getFecha(), match.getHoraInicio(), match.getUbicacion(),
                match.getEquipoA().getNombre(), match.getEquipoB().getNombre(), baseUrl + "/web/player/home");
        sendPlainTextEmail(to, subject, text);
    }

    private void sendPlainTextMatchUpdatedEmail(String to, String userName, Match match, String cambios) {
        String subject = generateUpdateSubject(cambios);  // también mejora el asunto en texto plano
        String text = String.format(
                "Hola %s,\n\nEl encuentro %s ha sido modificado. Los cambios son:\n%s\n\nRevisa los detalles en la plataforma.\n\n%s",
                userName, match.getJornada(), cambios, baseUrl + "/web/player/home");
        sendPlainTextEmail(to, subject, text);
    }

    private void sendPlainTextMatchCancelledEmail(String to, String userName, Match match) {
        String subject = "❌ Encuentro cancelado - Teams FC";
        String text = String.format(
                "Hola %s,\n\nEl encuentro %s (fecha: %s, hora: %s, ubicación: %s, equipos: %s vs %s) ha sido cancelado.\n\nAnte cualquier duda, contacta al administrador.",
                userName, match.getJornada(), match.getFecha(), match.getHoraInicio(), match.getUbicacion(),
                match.getEquipoA().getNombre(), match.getEquipoB().getNombre());
        sendPlainTextEmail(to, subject, text);
    }

    private void sendPlainTextMatchFinishedEmail(String to, String userName, Match match, String resultado) {
        String subject = "🏁 Resultados del encuentro - Teams FC";
        String equipoANombre = match.getEquipoA() != null ? match.getEquipoA().getNombre() : "Equipo A";
        String equipoBNombre = match.getEquipoB() != null ? match.getEquipoB().getNombre() : "Equipo B";
        String text = String.format(
                "Hola %s,\n\nEl encuentro %s ha finalizado con el resultado: %s %s %s\n\nPuedes ver las estadísticas completas en la plataforma.\n\n%s",
                userName, match.getJornada(), equipoANombre, resultado, equipoBNombre, baseUrl + "/web/player/home");
        sendPlainTextEmail(to, subject, text);
    }

    // -------------------------------------------------------------------------
    // Generadores de contenido
    // -------------------------------------------------------------------------

    private String createHtmlEmailContent(String resetLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #007bff; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .button { display: inline-block; padding: 12px 24px; background-color: #007bff; 
                             color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
                    .footer { margin-top: 30px; padding-top: 20px; border-top: 1px solid #ddd; 
                             color: #666; font-size: 14px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Teams FC</h1>
                    </div>
                    <div class="content">
                        <h2>Recuperación de Contraseña</h2>
                        <p>Hemos recibido una solicitud para restablecer tu contraseña.</p>
                        <p>Haz clic en el siguiente botón para crear una nueva contraseña:</p>
                        
                        <p style="text-align: center;">
                            <a href="%s" class="button">Restablecer Contraseña</a>
                        </p>
                        
                        <p>O copia y pega este enlace en tu navegador:</p>
                        <p style="word-break: break-all; background-color: #eee; padding: 10px; 
                           border-radius: 4px; font-family: monospace;">
                            %s
                        </p>
                        
                        <p><strong>⚠️ Este enlace expirará en 24 horas.</strong></p>
                        
                        <p>Si no solicitaste este cambio, puedes ignorar este email.</p>
                    </div>
                    <div class="footer">
                        <p>© 2026 Teams FC. Todos los derechos reservados.</p>
                        <p>Este es un email automático, por favor no respondas a este mensaje.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(resetLink, resetLink);
    }

    private String createPlainTextEmailContent(String resetLink) {
        return """
            RECUPERACIÓN DE CONTRASEÑA - TEAMS FC
            ======================================
            
            Hemos recibido una solicitud para restablecer tu contraseña.
            
            Para crear una nueva contraseña, visita el siguiente enlace:
            %s
            
            Este enlace expirará en 24 horas.
            
            Si no solicitaste este cambio, puedes ignorar este email.
            
            --
            Saludos,
            Equipo Teams FC
            
            © 2026 Teams FC. Todos los derechos reservados.
            Este es un email automático, por favor no respondas.
            """.formatted(resetLink);
    }
}