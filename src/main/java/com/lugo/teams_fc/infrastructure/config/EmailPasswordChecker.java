package com.lugo.teams_fc.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
@Component
@Slf4j
public class EmailPasswordChecker implements CommandLineRunner {

    @Value("${spring.mail.password}")
    private String mailPassword;

    @Override
    public void run(String... args) {
        log.info("\n" +
                        "╔══════════════════════════════════════════════════════╗\n" +
                        "║           VERIFICACIÓN DE CONTRASEÑA                 ║\n" +
                        "╠══════════════════════════════════════════════════════╣\n" +
                        "║ Contraseña cruda: '{}'\n" +
                        "║ Longitud: {} caracteres\n" +
                        "║ Tiene espacios: {}\n" +
                        "║ Sin espacios: '{}'\n" +
                        "║ Longitud sin espacios: {}\n" +
                        "╚══════════════════════════════════════════════════════╝",
                mailPassword,
                mailPassword.length(),
                mailPassword.contains(" ") ? "⚠️ SÍ (ERROR!)" : "✅ NO",
                mailPassword.replace(" ", ""),
                mailPassword.replace(" ", "").length()
        );

        if (mailPassword.contains(" ")) {
            log.error("\n" +
                    "❌❌❌ ERROR CRÍTICO ❌❌❌\n" +
                    "La contraseña TIENE ESPACIOS.\n" +
                    "Google te muestra: 'njwa pgqn lxnw nwzc'\n" +
                    "Pero debes usar: 'njwapgqnlxnwnwzc'\n" +
                    "\n" +
                    "SOLUCIÓN:\n" +
                    "1. Abre application.properties\n" +
                    "2. Cambia: 'njwa pgqn lxnw nwzc'\n" +
                    "3. Por: 'njwapgqnlxnwnwzc'\n" +
                    "4. Reinicia la aplicación");
        }
    }
}