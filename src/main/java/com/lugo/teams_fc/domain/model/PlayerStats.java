package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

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
    @JoinColumn(name = "jugador_id", unique = true)
    private Player jugador;

    public void registrarParticipacion(PlayingPosition posicion) {
        totalParticipaciones++;
        if (posicion == PlayingPosition.ARQUERO) {
            vecesComoArquero++;
        }
    }

    // Calcula la posicion mas frecuente sin usar programación funcional
    public void actualizarPosicionMasFrecuente(List<ParticipationPlayer> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) {
            posicionMasFrecuente = null;
            return;
        }
        // Contar frecuencia de cada posicion
        int maxCount = 0;
        PlayingPosition mostFrequent = null;

        for (PlayingPosition p : PlayingPosition.values()) {
            int count = 0;
            for (ParticipationPlayer part : participaciones) {
                if (p.equals(part.getPosicionDeJuego())) {
                    count++;
                }
            }
            if (count > maxCount) {
                maxCount = count;
                mostFrequent = p;
            }
        }

        posicionMasFrecuente = mostFrequent;
    }
}