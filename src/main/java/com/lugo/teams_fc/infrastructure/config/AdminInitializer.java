package com.lugo.teams_fc.infrastructure.config;

import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;

@Configuration
public class AdminInitializer {

    @Bean
    public CommandLineRunner createAdmin(PlayerRepository repository) {
        return args -> {
            String username = "emersonCataño";
            if (repository.findAll().stream().noneMatch(p -> p.getUserName().equals(username))) {

                PersonalData personalData = new PersonalData(
                        "Calle 123",
                        "300123456",
                        "admin2@ias.com",
                        new BCryptPasswordEncoder().encode("admin2"),
                        "Centro",
                        "310514772",
                        40,
                        "SaludTotal",
                        true,
                        LocalDateTime.now()
                );


                Player admin = new Player(
                        null,
                        username,
                        "emerson",
                        "cataño",
                        "",
                        PlayingPosition.DEFENSA,
                        personalData,
                        LocalDateTime.now(),
                        RoleType.ADMIN
                );

                repository.save(admin);
                System.out.println("✅ Admin creado automáticamente con username: " + username);
            } else {
                System.out.println("✅ Admin ya existente, no se crea otro.");
            }
        };
    }
}
