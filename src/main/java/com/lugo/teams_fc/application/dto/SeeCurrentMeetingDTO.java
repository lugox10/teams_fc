package com.lugo.teams_fc.application.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SeeCurrentMeetingDTO {
    private Long id;
    private String jornada;
    private LocalDate fecha;
    private String ubicacion;
    private LocalTime horaInicio;
    private int duracion;
    private String tipoDeCancha;
    private String fotoCancha;
    private String observaciones;

    // 🚀 aquí ya no es un DTO interno, sino tu TeamDTO completo
    private List<TeamDTO> equipos;
}
