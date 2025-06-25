package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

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

    @Enumerated(EnumType.STRING)
    private PlayingPosition posicionDeJuego;

    private int golesMarcados;
    private int asistencias;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_id", nullable = false)
    @JsonBackReference
    private Player jugador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encuentro_id", nullable = false)
    @JsonBackReference
    private Match encuentro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id", nullable = false)
    @JsonBackReference
    private Team equipo;  // ← Agregada correctamente


}
