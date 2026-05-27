package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class PlayerRegistroDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Pattern(regexp = "^[\\p{L}]{3,15}$", message = "El nombre solo puede contener letras, sin espacios, entre 3 y 15 caracteres")
    private String name;

    @NotBlank(message = "El apellido es obligatorio")
    @Pattern(regexp = "^[\\p{L}]{3,15}$", message = "El apellido solo puede contener letras, sin espacios, entre 3 y 15 caracteres")
    private String lastName;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Pattern(regexp = "^[a-zA-Z0-9_áéíóúÁÉÍÓÚñÑ.@-]{3,20}$", message = "Username inválido (solo letras, números, puntos, guiones, sin espacios, 3-20 caracteres)")
    private String userName;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Email inválido")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    private String password;

    @NotNull(message = "Debes seleccionar una posición")
    private PlayingPosition playingPosition;

    @NotNull(message = "La edad es obligatoria")
    @Min(value = 18, message = "Debes ser mayor de 18 años")
    @Max(value = 80, message = "Edad fuera de rango")
    private Integer edad;

    private boolean termsAccepted;

    private MultipartFile foto; // opcional
}