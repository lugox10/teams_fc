package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Schema(description = "DTO para representar un encuentro")
public class MatchDTO {

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @NotNull(message = "La fecha no puede ser nula")
    private LocalDate fecha;


    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    private String ubicacion;

    @NotNull(message = "La hora de inicio no puede ser nula")
    private LocalTime horaInicio;

    private MultipartFile fotoCancha;
    private String rutaFotoCancha;


    private String tipoDeCancha;

    @Min(value = 30, message = "La duración mínima debe ser 30 minutos")
    private int duracion;


    private String clima;
    private EstadoEncuentro estado;

    private Integer golesEquipoA;

    private Integer golesEquipoB;

    @Column (length = 1000)
    private String observaciones; // Observaciones generales del Match

    // 🔥 Equipos con sus observaciones al crearse
    private EquiposDTO equipoA;

    private EquiposDTO equipoB;

    private boolean notificar;                // Indica si se deben enviar notificaciones
    private boolean notificarATodos;          // true = enviar a todos, false = solo a seleccionados
    private List<Long> jugadoresSeleccionados;

    @Data
    public static class EquiposDTO {
        @NotBlank(message = "El nombre del equipo no puede estar vacío")
        private String nombre;
        private String observacionesTeam; // Observaciones generales del equipo
    }
}