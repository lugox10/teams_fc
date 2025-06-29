package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import jakarta.validation.constraints.*;
@Getter
@Setter
public class MatchDTO {

    @NotNull(message = "La fecha no puede ser nula")
    @FutureOrPresent(message = "La fecha debe ser hoy o en el futuro")
    private LocalDate fecha;

    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    @NotBlank(message = "La ubicación no puede estar vacía")
    private String ubicacion;

    @NotBlank(message = "El tipo de cancha no puede estar vacío")
    private String tipoDeCancha;

    @Min (value = 30, message = "La duración mínima debe ser 30 minutos")
    private int duracion;

    @NotBlank(message = "El clima no puede estar vacío")
    private String clima;

    @NotBlank(message = "El nombre del equipo A no puede estar vacío")
    private String nombreEquipoA;

    @NotBlank(message = "El nombre del equipo B no puede estar vacío")
    private String nombreEquipoB;

    // Getters y setters (si usás Lombok, anotá con @Data o @Getter/@Setter)
}



