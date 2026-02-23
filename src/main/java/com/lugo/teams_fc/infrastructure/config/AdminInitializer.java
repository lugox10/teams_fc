/*package com.lugo.teams_fc.infrastructure.config;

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

                // Usando Builder (más limpio)
                PersonalData personalData = PersonalData.builder()
                        .direccion("Calle 123")
                        .telefono("300123456")
                        .email("admin2@ias.com")
                        .password(new BCryptPasswordEncoder().encode("admin2"))
                        .barrioResidencia("Centro")
                        .telefonoEmergencia("310514772")
                        .edad(40)
                        .eps("SaludTotal")
                        .termsAccepted(true)
                        .termsAcceptedAt(LocalDateTime.now())
                        .resetToken(null)      // ← Inicia null
                        .tokenExpiration(null) // ← Inicia null
                        .build();

                Player admin = Player.builder()
                        .userName(username)
                        .name("emerson")
                        .lastName("cataño")
                        .photo("")
                        .playingPosition(PlayingPosition.DEFENSA)
                        .personalData(personalData)
                        .registrationDate(LocalDateTime.now())
                        .role(RoleType.ADMIN)
                        .build();

                repository.save(admin);
                System.out.println("✅ Admin creado automáticamente con username: " + username);
            } else {
                System.out.println("✅ Admin ya existente, no se crea otro.");
            }
        };
    }
}*/