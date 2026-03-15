package com.lugo.teams_fc.application.dto.leagueDTO;

import jakarta.persistence.Column;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Data
public class RegistroYCrearAdminLigaDTO {
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 3, max = 20)
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Formato de username inválido")
    private String userName;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 15)
    @Pattern(regexp = "^[\\p{L}]+$", message = "El nombre solo puede contener letras")
    private String name;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(min = 3, max = 15)
    @Pattern(regexp = "^[\\p{L}]+$", message = "El apellido solo puede contener letras")
    private String lastName;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Formato de email inválido")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 4, message = "La contraseña debe tener al menos 4 caracteres")
    private String password;

    @Pattern(regexp = "^\\d{7,15}$", message = "El teléfono debe contener solo dígitos (7-15)")
    private String telefono;

    @AssertTrue(message = "Debes aceptar los términos y condiciones")
    private boolean termsAccepted;

    private LocalDateTime termsAcceptedAt;

    // Datos de la liga
    @NotBlank(message = "El nombre de la liga es obligatorio")
    @Size(min = 3, max = 50)
    @Pattern(regexp = "^[\\p{L}0-9 .-]{3,50}$", message = "El nombre de la liga puede contener letras," +
            " números, espacios, puntos y guiones")
    private String nombreLiga;

    private MultipartFile logoLiga;

    @Min(1) @Max(1000)
    private Integer maxPlayers = 40;
}