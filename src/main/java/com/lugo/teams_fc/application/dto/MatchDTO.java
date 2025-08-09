package com.lugo.teams_fc.application.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.micrometer.common.lang.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class MatchDTO {

    @NotNull(message = "La fecha no puede ser nula")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;


    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    @NotBlank(message = "La ubicación no puede estar vacía")
    private String ubicacion;

    @Schema (description = "Hora de inicio del encuentro")
    @NotNull(message = "La hora de inicio no puede ser nula")
    private LocalTime horaInicio;

    @Schema(description = "Nombre del archivo de la foto de la cancha")
    @Nullable
    private MultipartFile fotoCancha;     // para recibir el archivo del formulario
    private String rutaFotoCancha;        // para guardar la ruta real que usás en la entidad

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

    private Integer golesEquipoA;
    private Integer golesEquipoB;

    @Column(length = 1000)
    private String observaciones;


}



