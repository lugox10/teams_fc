package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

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

    private LocalDate fecha;

    private String jornada;

    @Enumerated(EnumType.STRING)
    private EstadoEncuentro estado; // Enum: PENDIENTE, FINALIZADO, CANCELADO

    private String ubicacion;

    private String tipoDeCancha;

    private int duracion; // En minutos

    private String clima;

    @OneToMany(mappedBy = "encuentro", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<ParticipationPlayer> participaciones;

    @OneToMany(mappedBy = "encuentro", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<Team> equipos;

}
