package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "estadisticas_jugador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int totalParticipaciones;
    private int totalGoles;
    private int totalAsistencias;
    private int vecesComoArquero;
    private int partidosGanados;
    private int partidosEmpatados;

    @Enumerated(EnumType.STRING)
    private PlayingPosition posicionMasFrecuente;

    @OneToOne
    @JoinColumn(name = "jugador_id")
    private Player jugador;
}
