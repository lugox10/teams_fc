// --- Match.java ---
package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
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

    // mapeo a la columna real hora_inicio
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    private String jornada;
    private String ubicacion;

    @Column(name = "tipo_de_cancha")
    private String tipoDeCancha;

    @Column(name = "duracion", nullable = false)
    private int duracion;

    private String clima;

    @Column(name = "foto_cancha")
    private String fotoCancha;

    @Column(length = 1000)
    private String observaciones;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoEncuentro estado;


    @OneToMany(mappedBy = "encuentro", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ParticipationPlayer> participaciones;

    // Quité cascade = CascadeType.ALL — no queremos que borrar/guardar el Match persista o borre equipos automáticamente
    @ManyToOne(optional = true)
    @JoinColumn(name = "equipo_a_id", nullable = true)
    private Team equipoA;

    @ManyToOne(optional = true)
    @JoinColumn(name = "equipo_b_id", nullable = true)
    private Team equipoB;

    @Column(name = "goles_equipoa")
    private Integer golesEquipoA;

    @Column(name = "goles_equipob")
    private Integer golesEquipoB;

    @Column(name = "qr_path")
    private String qrPath;

    @Column(name = "qr_updated_at")
    private LocalDateTime qrUpdatedAt;

    @Transient
    @JsonIgnore
    public List<Player> getJugadoresConfirmados() {
        if (participaciones == null) return List.of();
        return participaciones.stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .map(ParticipationPlayer::getJugador)
                .collect(Collectors.toList());
    }

    @Transient
    @JsonIgnore
    public int getCantidadJugadoresConfirmados() {
        return getJugadoresConfirmados().size();
    }

    // === NUEVOS CAMPOS PARA MULTI‑LIGA ===
    @Column(name = "league_id", nullable = false)
    private Long leagueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_id", insertable = false, updatable = false)
    private League league;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private Player createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_format", nullable = false)
    private MatchFormat matchFormat = MatchFormat.F11V11;

    private String fotoUrlThumb;   // 400px
    private String fotoUrlMedium;  // 800px
    private String fotoUrlLarge;   // 1200px
    private String fotoUrlXlarge;  // 1920px
}
