package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "Resumen de un encuentro con datos básicos para listado o historial")
public class MatchResumenDTO {

    @Schema(description = "Fecha del partido", example = "2025-06-10")
    @NotNull(message = "La fecha no puede ser nula")
    private LocalDate fecha;

    @Schema(description = "Jornada o número de fecha", example = "5")
    @NotBlank(message = "La jornada no puede estar vacía")
    private String jornada;

    @Schema(description = "Ubicación o cancha", example = "Parque Rivadavia")
    @NotBlank(message = "La ubicación no puede estar vacía")
    private String ubicacion;

    @Schema(description = "Estado actual del partido", example = "FINALIZADO")
    @NotNull(message = "El estado del encuentro es obligatorio")
    private EstadoEncuentro estado;

    @Schema(description = "Cantidad de jugadores confirmados", example = "18")
    @Min(value = 0, message = "Debe haber al menos 0 jugadores")
    private int jugadoresConfirmados;
    @Schema(description = "ID del encuentro", example = "42")
    private Long id;

    @Schema(description = "Goles marcados por el Equipo A", example = "3")
    @Min(value = 0, message = "Los goles deben ser 0 o más")
    private int golesEquipoA;

    @Schema(description = "Goles marcados por el Equipo B", example = "2")
    @Min(value = 0, message = "Los goles deben ser 0 o más")
    private int golesEquipoB;

    @Schema(description = "Nombre del Equipo A", example = "Los Dragones")
    @NotBlank(message = "El nombre del equipo A no puede estar vacío")
    private String nombreEquipoA;

    @Schema(description = "Nombre del Equipo B", example = "Los Halcones")
    @NotBlank(message = "El nombre del equipo B no puede estar vacío")
    private String nombreEquipoB;


}
