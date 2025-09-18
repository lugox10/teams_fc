    // ParticipationStatusDTO.java
    package com.lugo.teams_fc.application.dto;

    import com.lugo.teams_fc.domain.model.Player;
    import com.lugo.teams_fc.domain.model.PlayingPosition;
    import io.swagger.v3.oas.annotations.media.Schema;
    import lombok.*;

    import java.time.LocalDate;
    import java.time.LocalTime;


    @Schema(description = "Estado actual de participación del jugador")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public class ParticipationStatusDTO {

        @Schema(description = "Indica si el jugador ya está confirmado", example = "true")
        private boolean confirmado;

        @Schema(description = "Nombre del equipo asignado", example = "Los Titanes")
        private String equipo;

        @Schema(description = "Posición de juego asignada", example = "DELANTERO")
        private PlayingPosition posicion;

        @Schema(description = "ID del encuentro", example = "4")
        private Long encuentroId;

        private String jornada;
        private LocalDate fecha;
        private LocalTime hora;

        @Schema(description = "Indica si el jugador marcó pago inmediato", example = "true")
        private boolean pagoInmediato;

        @Schema(description = "Indica si el jugador marcó que pagará después", example = "false")
        private boolean pagaraDespues;

        @Schema(description = "Indica si el pago fue confirmado por el admin", example = "true")
        private boolean confirmadoPorAdmin;

        @Schema(description = "¿Participación cancelada?")
        private boolean cancelada;


    }

