package com.lugo.teams_fc.infrastructure.thymeleaf.auth;



import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestEmailController {

    @Autowired
    private JavaMailSender mailSender;

    @GetMapping("/email")
    public String testEmail() {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo("Andreslugox@gmail.com");
            message.setSubject("Prueba desde Teams FC");
            message.setText("Si recibes esto, el email está funcionando.");

            mailSender.send(message);
            return "✅ Email enviado exitosamente! Revisa tu bandeja.";

        } catch (Exception e) {
            return "❌ Error: " + e.getMessage() +
                    "<br><br><strong>Solución:</strong><br>" +
                    "1. Agrega en pom.xml: spring-boot-starter-mail<br>" +
                    "2. Configura application.properties<br>" +
                    "3. Usa CONTRASEÑA DE APLICACIÓN (16 chars)<br>" +
                    "Error detallado: " + e.toString();
        }
    }
}