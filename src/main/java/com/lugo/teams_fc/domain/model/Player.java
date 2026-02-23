package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "players")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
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
    private PlayingPosition playingPosition;

    @Embedded
    private PersonalData personalData;

    @Builder.Default
    @Column(updatable = false)
    private LocalDateTime registrationDate = LocalDateTime.now();

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private RoleType role = RoleType.USER;

    @Column(name = "league_id", nullable = true)
    private Long leagueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_id", insertable = false, updatable = false)
    private League league;
}
