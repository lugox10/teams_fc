package com.lugo.teams_fc;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TeamsFcApplication {

    public static void main(String[] args) {

            try {
                Dotenv dotenv = Dotenv.load(); // si usás dotenv
                SpringApplication.run(TeamsFcApplication.class, args);
            } catch (Exception e) {
                System.err.println("💥 Error al iniciar la app: " + e.getMessage());
                e.printStackTrace();
            }
        }

}
