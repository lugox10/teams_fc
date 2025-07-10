
package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.Match;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Getter
@Setter
@Data
public class SeeCurrentMeetingDTO {
    private Long id;
    private String jornada;
    private LocalDate fecha;
    private String ubicacion;
    private LocalTime horaInicio;
    private int duracion;
    private String tipoDeCancha;
    private List<EquipoDTO> equipos;
    private String fotoCancha;


    @Data
    public static class EquipoDTO {
        private String nombre;
        private List<JugadorDTO> jugadores;
    }

    @Data
    public static class JugadorDTO {
        private String username;
        private String posicion;
    }
}  