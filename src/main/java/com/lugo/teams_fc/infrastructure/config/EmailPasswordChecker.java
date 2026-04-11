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

        if (mailPassword.contains(" ")) {
            log.error("The email password contains spaces. Please check your configuration.");
        } else {
            log.info("Email password looks good.");
        }
    }
}