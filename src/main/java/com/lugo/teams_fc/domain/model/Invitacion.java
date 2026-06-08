package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "invitaciones")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Invitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(nullable = false)
    private Long encuentroId;

    @Column(nullable = false)
    private LocalDateTime fechaExpiracion;

    @Builder.Default
    private boolean usado = false;

    @Builder.Default
    private LocalDateTime fechaCreacion = LocalDateTime.now();
}