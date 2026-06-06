package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "Estado actual de participación del jugador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParticipationPlayerDTO {

    @Schema(description = "ID de la participación")
    private Long id;

    @Schema(description = "ID del jugador")
    private Long jugadorId;

    @Schema(description = "Nombre completo del jugador")
    private String nombreJugador;

    @Schema(description = "Nombre de usuario del jugador")
    private String userName;

    @Schema(description = "ID del encuentro")
    private Long encuentroId;

    @Schema(description = "Nombre de la jornada")
    private String jornada;

    @Schema(description = "Fecha del encuentro (formato dd/MM/yyyy)")
    private String fecha;

    // --- posición: mantenemos tu campo y añadimos alias usados por el template ---
    @Schema(description = "Posición de juego confirmada")
    private PlayingPosition posicionDeJuego;

    // alias para thymeleaf: participationPlayer.posicion (enum) y posicionNombre (string)
    private PlayingPosition posicion;
    private String posicionNombre;

    @Schema(description = "¿Confirmó asistencia?")
    private boolean asistenciaConfirmada;

    @Schema(description = "¿Jugó como arquero?")
    private boolean fueArquero;

    @Schema(description = "Goles marcados por el jugador")
    private Integer golesMarcados;

    @Schema(description = "Asistencias realizadas por el jugador")
    private Integer asistencias;

    // --- equipo: mantenemos nombreEquipo y añadimos alias ---
    @Schema(description = "Nombre del equipo asignado")
    private String nombreEquipo;

    // alias para thymeleaf: participationPlayer.equipo y participationPlayer.equipoNombre
    private String equipo;
    private String equipoNombre;
    private Long equipoId;

    @Schema(description = "¿Participación cancelada?")
    private boolean cancelada;

    // --- flags de pago / admin (usados en template) ---
    private boolean pagoInmediato;
    private boolean pagaraDespues;
    private boolean confirmadoPorAdmin;
    @Schema(description = "Mensaje de error en la confirmación (si existe)")
    private String mensajeError;

    @Schema(description = "URL de la foto de perfil del jugador")
    private String photoUrl;

    private boolean esInvitado;
    private String invitadoUsername;
    private String invitadoNombre;
    private String invitadoApellido;
// getters y setterspublic boolean isEsInvitado() { return esInvitado; }
//public void setEsInvitado(boolean esInvitado) { this.esInvitado = esInvitado; }

}
