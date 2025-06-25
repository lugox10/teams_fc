package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "encuentros")  // Asegúrate de que coincida con tu base de datos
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

    // Otros campos que necesites...
}
