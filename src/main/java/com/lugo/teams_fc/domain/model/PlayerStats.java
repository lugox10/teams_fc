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
@Builder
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

    @Builder.Default
    @Column(name = "cancelaciones", nullable = false)
    private Integer cancelaciones = 0;

    @Enumerated(EnumType.STRING)
    private PlayingPosition posicionMasFrecuente;

    @OneToOne
    @JoinColumn(name = "jugador_id", unique = true)
    private Player jugador;

    /**
     * Registra una participación en la estadística,
     * incrementa totalParticipaciones y vecesComoArquero si aplica.
     */
    public void registrarParticipacion(PlayingPosition posicion) {
        totalParticipaciones++;
        if (posicion == PlayingPosition.ARQUERO) {
            vecesComoArquero++;
        }
    }

    /**
     * Registra una cancelación y actualiza el contador.
     */
    public void registrarCancelacion() {
        if (cancelaciones == null) {
            cancelaciones = 0;
        }
        cancelaciones++;
    }

    /**
     * Actualiza la posición más frecuente basada en la lista de participaciones.
     */
    public void actualizarPosicionMasFrecuente(List<ParticipationPlayer> participaciones) {
        if (participaciones == null || participaciones.isEmpty()) {
            posicionMasFrecuente = null;
            return;
        }

        if (participaciones.size() == 1) {
            posicionMasFrecuente = participaciones.get(0).getPosicionDeJuego();
            return;
        }

        PlayingPosition masFrecuente = null;
        int maxCount = 0;

        for (PlayingPosition posicion : PlayingPosition.values()) {
            int count = 0;
            for (ParticipationPlayer p : participaciones) {
                if (posicion.equals(p.getPosicionDeJuego())) {
                    count++;
                }
            }
            if (count > maxCount) {
                maxCount = count;
                masFrecuente = posicion;
            }
        }

        posicionMasFrecuente = masFrecuente;
    }

    public void registrarCancelacionParticipacion(PlayingPosition posicion) {
        if (totalParticipaciones > 0) {
            totalParticipaciones--;
        }
        if (posicion == PlayingPosition.ARQUERO && vecesComoArquero > 0) {
            vecesComoArquero--;
        }
        registrarCancelacion(); // mantiene el contador de cancelaciones
    }

}
