package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "DTO para representar un encuentro")
public class MatchDTO {

    @NotNull(message = "La fecha no puede ser nula")
    private LocalDate fecha;

    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    @NotBlank(message = "La ubicación no puede estar vacía")
    private String ubicacion;

    @NotNull(message = "La hora de inicio no puede ser nula")
    private LocalTime horaInicio;

    private MultipartFile fotoCancha;
    private String rutaFotoCancha;

    @NotBlank(message = "El tipo de cancha no puede estar vacío")
    private String tipoDeCancha;

    @Min(value = 30, message = "La duración mínima debe ser 30 minutos")
    private int duracion;

    @NotBlank(message = "El clima no puede estar vacío")
    private String clima;
    private EstadoEncuentro estado;

    private Integer golesEquipoA;
    private Integer golesEquipoB;

    @Column (length = 1000)
    private String observaciones; // Observaciones generales del Match

    // 🔥 Equipos con sus observaciones al crearse
    private EquiposDTO equipoA;
    private EquiposDTO equipoB;

    @Data
    public static class EquiposDTO {
        @NotBlank(message = "El nombre del equipo no puede estar vacío")
        private String nombre;
        private String observacionesTeam; // Observaciones generales del equipo
    }
}
