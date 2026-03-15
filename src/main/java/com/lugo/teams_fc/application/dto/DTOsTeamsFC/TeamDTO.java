package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.ResultadoEquipo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;
@Data

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "DTO para representar un equipo")
public class TeamDTO {
    private Long id;
    private String nombre;
    private String observacionesTeam;
    private ResultadoEquipo resultado;
    private List<ParticipationPlayerDTO> jugadores;
    // private String fotoEquipo; //para el futuro, si se quiere agregar una foto del equipo

    @Schema(description = "Cantidad de goles marcados por el equipo")
    private int totalGolesMarcados;

    @Schema(description = "Cantidad de asistencias realizadas por el equipo")
    private int asistencias;

    @Schema(description = "Cantidad de goles recibidos por el equipo")
    private int golesRecibidos;

    @Schema(description = "Cantidad de partidos jugados por el equipo")
    private int partidosJugados;



    public TeamDTO(String nombre) {
        this.nombre = nombre;
    }
}