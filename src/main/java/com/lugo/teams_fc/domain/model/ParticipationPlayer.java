package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Builder
@Entity
@Table(name = "participaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParticipationPlayer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean asistenciaConfirmada;
    private boolean fueArquero;

    @Builder.Default
    @Column(name = "cancelada")
    private boolean cancelada = false;

    private Integer golesMarcados;
    private Integer asistencias;

    @Enumerated(EnumType.STRING)
    private PlayingPosition posicionDeJuego;


    // Relación con jugador (ahora permitiendo null)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_id")
    @JsonBackReference
    private Player jugador;   // puede ser null para invitados

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encuentro_id", nullable = false)
    @JsonBackReference
    private Match encuentro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id", nullable = false)
    @JsonBackReference
    private Team equipo;

    // ParticipationPlayer.java
    @Column(name = "pago_inmediato")
    private boolean pagoInmediato;

    @Column(name = "pagara_despues")
    private boolean pagaraDespues;

    @Column(name = "pago_confirmado")
    private boolean confirmadoPorAdmin;


    @Column(name = "league_id", nullable = false)
    private Long leagueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_id", insertable = false, updatable = false)
    private League league;

    // Dentro de la clase Participacion, agrega:
    @Builder.Default
    @Column(name = "es_invitado", nullable = false)
    private boolean esInvitado = false;

    // Nuevos campos para invitados
    private String invitadoUsername;
    private String invitadoNombre;
    private String invitadoApellido;

}

