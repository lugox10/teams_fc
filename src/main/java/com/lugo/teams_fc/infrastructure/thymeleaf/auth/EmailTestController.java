package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/email-test")
public class EmailTestController {

    @Autowired
    private JavaMailSender mailSender;

    @GetMapping("/send")
    public ResponseEntity<String> sendTest() {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo("lugofutbol10@gmail.com");
            message.setSubject("✅ PRUEBA FINAL - Teams FC");
            message.setText("""
                ¡FELICIDADES!
                
                Tu configuración de email está funcionando correctamente.
                
                Detalles:
                - Usuario: lugofutbol10@gmail.com
                - Servidor: smtp.gmail.com:587
                - Contraseña: 16 caracteres sin espacios
                
                ¡Ahora puedes implementar la recuperación de contraseña!
                """);

            mailSender.send(message);

            return ResponseEntity.ok("""
                <html>
                <body style="font-family: Arial, sans-serif; padding: 20px;">
                    <h2 style="color: green;">✅ EMAIL ENVIADO EXITOSAMENTE</h2>
                    <p>Revisa tu bandeja: <strong>lugofutbol10@gmail.com</strong></p>
                    <p>Contraseña usada: njwapgqnlxnwnwzc (16 caracteres sin espacios)</p>
                    <p><a href="/login">Volver al login</a></p>
                </body>
                </html>
                """);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("""
                <html>
                <body style="font-family: Arial, sans-serif; padding: 20px;">
                    <h2 style="color: red;">❌ ERROR ENVIANDO EMAIL</h2>
                    <p><strong>Error:</strong> %s</p>
                    <p><strong>Detalles:</strong> %s</p>
                    <h3>Verifica:</h3>
                    <ol>
                        <li>Contraseña SIN espacios: njwapgqnlxnwnwzc</li>
                        <li>Verificación en 2 pasos ACTIVADA</li>
                        <li>Contraseña de aplicación generada HOY</li>
                    </ol>
                    <p><a href="/login">Volver al login</a></p>
                </body>
                </html>
                """.formatted(e.getMessage(), e.toString()));
        }
    }
}