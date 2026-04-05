package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    @Size(min = 3, max = 15, message = "El nombre debe tener entre 3 y 15 caracteres")
    @Pattern(regexp = "^[\\p{L}]{3,15}$",
            message = "El nombre solo puede contener letras, sin espacios")
    private String name;

    @Size(min = 3, max = 15, message = "El apellido debe tener entre 3 y 15 caracteres")
    @Pattern(regexp = "^[\\p{L}]{3,15}$",
            message = "El apellido solo puede contener letras (sin números ni símbolos), y sin espacios")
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


    // Setters personalizados que limpian espacios
    public void setUserName(String userName) {
        this.userName = (userName != null) ? userName.trim() : null;
    }

    public void setName(String name) {
        this.name = (name != null) ? name.trim() : null;
    }

    public void setLastName(String lastName) {
        this.lastName = (lastName != null) ? lastName.trim() : null;
    }
}
