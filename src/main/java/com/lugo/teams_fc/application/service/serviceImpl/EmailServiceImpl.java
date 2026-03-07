package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.base-url:http://localhost:8080/teams-fc}")
    private String baseUrl;

    @Value("${spring.mail.username:#{null}}")
    private String emailUsername;

    @Value("${app.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${app.email.html-enabled:true}")
    private boolean htmlEnabled;

    // ========================== MÉTODOS PÚBLICOS (IMPLEMENTACIÓN DE INTERFAZ) ==========================

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String resetToken) {
        String resetLink = baseUrl + "/web/auth/reset-password?token=" + resetToken;

        logPasswordResetInfo(toEmail, resetLink);

        if (!emailEnabled || emailUsername == null || emailUsername.isBlank()) {
            log.warn("📧 Email deshabilitado o no configurado. Enlace para {}: {}", toEmail, resetLink);
            return;
        }

        try {
            if (htmlEnabled) {
                sendHtmlResetEmail(toEmail, resetLink);
            } else {
                sendPlainTextResetEmail(toEmail, resetLink);
            }
            log.info("✅ Email de recuperación enviado a: {}", toEmail);
        } catch (Exception e) {
            log.error("❌ Error enviando email a {}: {}", toEmail, e.getMessage());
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

        if (!emailEnabled || emailUsername == null || emailUsername.isBlank()) {
            log.warn("📧 Email deshabilitado o no configurado. Las credenciales solo se mostraron en consola.");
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
            log.error("❌ Error enviando credenciales a {}: {}", destinatario, e.getMessage());
        }
    }

    @Override
    public void sendTestEmail(String toEmail) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("✅ Prueba de Email - Teams FC");
            message.setText("""
                ¡Hola!
                
                Este es un email de prueba desde Teams FC.
                
                Si recibes este mensaje, la configuración de email está funcionando correctamente.
                
                Configuración actual:
                - Servidor: %s
                - Usuario: %s
                - Base URL: %s
                
                Saludos,
                Equipo de Desarrollo
                """.formatted(
                    emailUsername != null ? "Configurado" : "No configurado",
                    emailUsername != null ? emailUsername : "No configurado",
                    baseUrl
            ));
            mailSender.send(message);
            log.info("✅ Email de prueba enviado a: {}", toEmail);
        } catch (Exception e) {
            log.error("❌ Error enviando email de prueba: {}", e.getMessage());
        }
    }

    // ========================== MÉTODOS PRIVADOS AUXILIARES ==========================

    private void logPasswordResetInfo(String toEmail, String resetLink) {
        log.info("\n╔══════════════════════════════════════════════════════╗\n" +
                        "║                🔐 RECUPERACIÓN DE CONTRASEÑA         ║\n" +
                        "╠══════════════════════════════════════════════════════╣\n" +
                        "║ Para: {}\n║ Enlace: {}\n║ Tiempo: {}\n" +
                        "╚══════════════════════════════════════════════════════╝",
                toEmail, resetLink, java.time.LocalDateTime.now());
    }

    private void sendHtmlResetEmail(String toEmail, String resetLink) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(toEmail);
        helper.setSubject("🔐 Recuperación de Contraseña - Teams FC");
        helper.setText(createHtmlEmailContent(resetLink), true);
        mailSender.send(message);
    }

    private void sendPlainTextResetEmail(String toEmail, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Recuperación de Contraseña - Teams FC");
        message.setText(createPlainTextEmailContent(resetLink));
        mailSender.send(message);
    }

    private void enviarCredencialesHtml(String destinatario, String usuario, String password) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(destinatario);
        helper.setSubject("Bienvenido a Teams FC - Tus credenciales de administrador");

        String htmlContent = """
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
                <div class="header">
                    <h1>Teams FC</h1>
                </div>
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
                    <p>© 2024 Teams FC. Todos los derechos reservados.</p>
                    <p>Este es un email automático, por favor no respondas.</p>
                </div>
            </div>
        </body>
        </html>
        """.formatted(usuario, password, baseUrl, baseUrl);

        helper.setText(htmlContent, true);
        mailSender.send(message);
    }

    private void enviarCredencialesTextoPlano(String destinatario, String usuario, String password) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(destinatario);
        message.setSubject("Bienvenido a Teams FC - Tus credenciales de administrador");
        message.setText(String.format(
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
        ));
        mailSender.send(message);
    }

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
                        <p>© 2024 Teams FC. Todos los derechos reservados.</p>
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
            
            © 2024 Teams FC. Todos los derechos reservados.
            Este es un email automático, por favor no respondas.
            """.formatted(resetLink);
    }
}