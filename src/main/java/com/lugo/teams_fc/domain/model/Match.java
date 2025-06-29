package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Entity
@Table(name = "encuentros")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    private String jornada;
    private String ubicacion;
    private String tipoDeCancha;
    private int duracion; // en minutos
    private String clima;

    @Enumerated(EnumType.STRING)
    private EstadoEncuentro estado;

    @OneToMany(mappedBy = "encuentro", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ParticipationPlayer> participaciones;

    @OneToMany(mappedBy = "encuentro", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Team> equipos;

    // --- Métodos helper para uso en DTOs/resumenes ---

    /**
     * Devuelve la lista de jugadores que confirmaron participación en este encuentro.
     */
    @Transient
    @JsonIgnore
    public List<Player> getJugadoresConfirmados() {
        if (participaciones == null) return List.of();

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .map(ParticipationPlayer::getJugador)
                .collect(Collectors.toList());
    }

    /**
     * Devuelve la cantidad de jugadores confirmados para este partido.
     */
    @Transient
    @JsonIgnore
    public int getCantidadJugadoresConfirmados() {
        return getJugadoresConfirmados().size();
    }

    /**
     * Devuelve un mapa con la cantidad de jugadores confirmados por posición.
     */
    @Transient
    @JsonIgnore
    public Map<PlayingPosition, Long> getCantidadPorPosicion() {
        if (participaciones == null) return Map.of();

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .filter(p -> p.getPosicionDeJuego() != null)
                .collect(Collectors.groupingBy(
                        ParticipationPlayer::getPosicionDeJuego,
                        Collectors.counting()
                ));
    }

    /**
     * Devuelve una lista de participaciones confirmadas, útil para armar DTO de detalle.
     */
    @Transient
    @JsonIgnore
    public List<ParticipationPlayer> getParticipacionesConfirmadas() {
        if (participaciones == null) return List.of();

        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .toList();
    }
}
