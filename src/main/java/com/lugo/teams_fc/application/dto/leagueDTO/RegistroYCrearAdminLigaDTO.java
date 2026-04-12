package com.lugo.teams_fc.application.dto.leagueDTO;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;

@Data
public class RegistroYCrearAdminLigaDTO {

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 3, max = 20, message = "El nombre de usuario debe tener entre 3 y 20 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
            message = "El nombre de usuario solo puede contener letras, números, puntos, guiones o guion bajo")
    private String userName;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 15, message = "El nombre debe tener entre 3 y 15 caracteres")
    @Pattern(regexp = "^[\\p{L}]+$",
            message = "El nombre solo puede contener letras (sin espacios ni números)")
    private String name;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(min = 3, max = 15, message = "El apellido debe tener entre 3 y 15 caracteres")
    @Pattern(regexp = "^[\\p{L}]+$",
            message = "El apellido solo puede contener letras (sin espacios ni números)")
    private String lastName;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Debe ser un correo electrónico válido (ejemplo: nombre@dominio.com)")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 4, message = "La contraseña debe tener al menos 4 caracteres")
    private String password;

    @Pattern(regexp = "^\\d{7,15}$",
            message = "El teléfono debe contener solo dígitos (entre 7 y 15 números)")
    private String telefono;

    @AssertTrue(message = "Debes aceptar los términos y condiciones para continuar")
    private boolean termsAccepted;

    private LocalDateTime termsAcceptedAt;

    // Datos de la liga
    @NotBlank(message = "El nombre de la liga es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre de la liga debe tener entre 3 y 50 caracteres")
    @Pattern(regexp = "^[\\p{L}0-9 .-]{3,50}$",
            message = "El nombre de la liga solo puede contener letras, números, espacios, puntos o guiones")
    private String nombreLiga;

    private MultipartFile logoLiga;

    @Min(1)
    @Max(1000)
    private Integer maxPlayers = 40;

    // ========== NORMALIZACIÓN DE ESPACIOS ==========

// ========== SETTERS CORREGIDOS (SIN CONFUSIÓN) ==========

    // userName: SIN espacios (ej: "juan perez" -> "juanperez")
    public void setUserName(String userName) {
        this.userName = (userName != null) ? userName.trim().replaceAll("\\s+", "") : null;
    }

    // name: CON espacios normales (ej: "Juan   Carlos" -> "Juan Carlos")
    public void setName(String name) {
        this.name = (name != null) ? name.trim().replaceAll("\\s+", " ") : null;
    }

    // lastName: CON espacios normales
    public void setLastName(String lastName) {
        this.lastName = (lastName != null) ? lastName.trim().replaceAll("\\s+", " ") : null;
    }

    // email: SIN espacios (ej: "juan @ mail.com" -> "juan@mail.com")
    public void setEmail(String email) {
        this.email = (email != null) ? email.trim().replaceAll("\\s+", "") : null;
    }

    // password: solo trim extremos (respeta espacios internos)
    public void setPassword(String password) {
        this.password = (password != null) ? password.trim() : null;
    }

    // telefono: SIN espacios (ej: "300 123 456" -> "300123456")
    public void setTelefono(String telefono) {
        this.telefono = (telefono != null) ? telefono.trim().replaceAll("\\s+", "") : null;
    }

    // nombreLiga: CON espacios normales (ej: "liga    de    campeones   fc" -> "liga de campeones fc")
    public void setNombreLiga(String nombreLiga) {
        this.nombreLiga = (nombreLiga != null) ? nombreLiga.trim().replaceAll("\\s+", " ") : null;
    }
}