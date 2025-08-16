package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.micrometer.common.lang.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "DTO para representar un encuentro")
public class MatchDTO {

    @NotNull(message = "La fecha no puede ser nula")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    @NotBlank(message = "La ubicación no puede estar vacía")
    private String ubicacion;

    @NotNull(message = "La hora de inicio no puede ser nula")
    private LocalTime horaInicio;

    @NotBlank(message = "El tipo de cancha no puede estar vacío")
    private String tipoDeCancha;

    @Min(value = 30, message = "La duración mínima debe ser 30 minutos")
    private int duracion;

    @NotBlank(message = "El clima no puede estar vacío")
    private String clima;

    @Nullable
    private MultipartFile fotoCancha;     // Archivo recibido desde formulario
    private String rutaFotoCancha;        // Ruta real en la entidad

    @Valid
    @NotNull(message = "El equipo A no puede ser nulo")
    private TeamDTO equipoA;

    @Valid
    @NotNull(message = "El equipo B no puede ser nulo")
    private TeamDTO equipoB;

    private Integer golesEquipoA;
    private Integer golesEquipoB;

    private EstadoEncuentro estado;

    private String observaciones;
}
