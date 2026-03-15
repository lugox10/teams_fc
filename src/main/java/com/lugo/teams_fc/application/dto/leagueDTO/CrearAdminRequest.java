package com.lugo.teams_fc.application.dto.leagueDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CrearAdminRequest {
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 3, max = 20)
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Formato de username inválido")
    private String userName;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 15)
    @Pattern(regexp = "^[\\p{L}]+$", message = "El nombre solo puede contener letras")
    private String name;

    @Size(min = 3, max = 15)
    @Pattern(regexp = "^[\\p{L}]+$", message = "El apellido solo puede contener letras")
    private String lastName;

    @Email(message = "Debe ser un email válido")
    @NotBlank(message = "El email es obligatorio")
    private String email;

    @Pattern(regexp = "^\\d{7,15}$", message = "El teléfono debe tener entre 7 y 15 dígitos")
    private String telefono;
}