package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "players")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    @Column(name = "username", unique = true, nullable = false)
    private String userName;
    @NotNull
    private String name;
    private String lastName;
    private String photo;

    @Enumerated(EnumType.STRING)
    @NotNull
    private PlayingPosition playingPosition;

    @Embedded
    private PersonalData personalData;

    @Column(updatable = false)
    private LocalDateTime registrationDate = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private RoleType role = RoleType.USER; // Por defecto, todos son usuarios
}
