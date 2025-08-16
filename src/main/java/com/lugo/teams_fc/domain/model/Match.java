// --- Match.java ---
package com.lugo.teams_fc.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Entity
@Table (name = "encuentros")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Match {

    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @Column (name = "fecha", nullable = false)
    private LocalDate fecha;
    //falta la hpta hora del match  ahh....
    @Column (name = "horaInicio", nullable = false)
    private LocalTime horaInicio;//ok funciona

    private String jornada;
    private String ubicacion;
    private String tipoDeCancha;
    // la duracio ES en MINUTOS SI SO SI
    private int duracion;
    private String clima;
    @Column (name = "foto_cancha")
    private String fotoCancha; //

    @Column(length = 1000)
    private String observaciones; // Observaciones generales del match


    @Enumerated (EnumType.STRING)
    private EstadoEncuentro estado;

    @OneToMany (mappedBy = "encuentro", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ParticipationPlayer> participaciones;

    @ManyToOne (optional = true, cascade = CascadeType.ALL)//si algun dia quiero que se guarde un equipo por aparte debo quitar la cascada , esto solo si quiero ver historial  o estadisticasdel equipo
    @JoinColumn (name = "equipo_a_id", nullable = true)
    private Team equipoA;

    @ManyToOne (optional = true, cascade = CascadeType.ALL)
    @JoinColumn (name = "equipo_b_id", nullable = true)
    private Team equipoB;

    private Integer golesEquipoA;
    private Integer golesEquipoB;



    @Transient
    @JsonIgnore
    public List<Player> getJugadoresConfirmados () {
        if (participaciones == null) return List.of ();
        return participaciones.stream ().filter (ParticipationPlayer :: isAsistenciaConfirmada).map (ParticipationPlayer :: getJugador).collect (Collectors.toList ());
    }

    @Transient
    @JsonIgnore
    public int getCantidadJugadoresConfirmados () {
        return getJugadoresConfirmados ().size ();
    }

    public boolean isSinEncuentro () {
        return equipoA == null && equipoB == null && participaciones.isEmpty();
    }
}
