package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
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
    @Column(name = "username", unique = true, nullable = false)
    private String userName;

    private String name;
    private String lastName;
    private String photo;

    @Enumerated(EnumType.STRING)
    private PlayingPosition playingPosition;

    @Embedded
    private PersonalData personalData;

    private LocalDateTime registrationDate = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private RoleType role = RoleType.USER; // Por defecto, todos son usuarios
}
