package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "equipos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre; // nombreequipos

    @Enumerated(EnumType.STRING)
    private ResultadoEquipo resultado;

    @Column(name = "observaciones_team")
    private String observacionesTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encuentro_id", nullable = false)
    @JsonBackReference
    private Match encuentro;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "jugadores_por_equipo",
            joinColumns = @JoinColumn(name = "equipo_id"),
            inverseJoinColumns = @JoinColumn(name = "jugador_id")
    )
    private List<Player> jugadores = new ArrayList<>();

    @OneToMany(mappedBy = "equipo", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<ParticipationPlayer> participaciones;

    @Column(nullable = false)
    private int golesMarcados = 0;


}
