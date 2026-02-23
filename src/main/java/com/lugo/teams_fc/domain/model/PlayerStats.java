
package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
        import lombok.*;


@Entity
@Table(name = "estadisticas_jugador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerStats {

    @EmbeddedId
    private PlayerStatsId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("playerId")
    @JoinColumn(name = "jugador_id")
    private Player jugador;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("leagueId")
    @JoinColumn(name = "league_id")
    private League league;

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

    // === Métodos de negocio (adaptados) ===
    public void registrarParticipacion(PlayingPosition posicion) {
        totalParticipaciones++;
        if (posicion == PlayingPosition.ARQUERO) {
            vecesComoArquero++;
        }
    }

    public void registrarCancelacion() {
        if (cancelaciones == null) {
            cancelaciones = 0;
        }
        cancelaciones++;
    }

    public void registrarCancelacionParticipacion(PlayingPosition posicion) {
        if (totalParticipaciones > 0) {
            totalParticipaciones--;
        }
        if (posicion == PlayingPosition.ARQUERO && vecesComoArquero > 0) {
            vecesComoArquero--;
        }
        registrarCancelacion();
    }
}