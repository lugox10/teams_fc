package com.lugo.teams_fc.application.dto.leagueDTO;

import jakarta.persistence.Column;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Data
public class RegistroYCrearAdminLigaDTO {

    // --- Datos del administrador (usuario) ---
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 4, max = 15, message = "El username debe tener entre 4 y 15 caracteres")
    private String userName;

    @NotBlank(message = "El nombre es obligatorio")
    private String name;

    @NotBlank(message = "El apellido es obligatorio")
    private String lastName;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Formato de email inválido")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 4, message = "La contraseña debe tener al menos 6 caracteres")
    private String password;

    @Pattern(regexp = "\\d{7,15}", message = "El teléfono debe contener solo dígitos (7-15)")
    private String telefono; // opcional

    @AssertTrue(message = "Debes aceptar los términos y condiciones")
    private boolean termsAccepted;


    @Column(name = "terms_accepted_at", nullable = true)
    private LocalDateTime termsAcceptedAt;

    // --- Datos de la liga ---
    @NotBlank(message = "El nombre de la liga es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre de la liga debe tener entre 3 y 50 caracteres")
    private String nombreLiga;

    private MultipartFile logoLiga; // opcional

    @Min(value = 1, message = "El límite de jugadores debe ser al menos 1")
    @Max(value = 1000, message = "El límite de jugadores no puede exceder 1000")
    private Integer maxPlayers = 60; // valor por defecto
}