package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import org.hibernate.annotations.Formula;

import java.time.LocalDateTime;

@Entity
@Table(name = "leagues")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class League {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    @Pattern(regexp = "^[\\p{L}0-9 .-]{3,20}$",
            message = "El nombre de la liga solo puede contener letras, números, espacios, puntos y guiones, y debe tener entre 3 y 50 caracteres")
    private String name;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private Player createdBy;

    @Column(name = "logo_path")
    private String logoPath;

    @Column(name = "max_players", nullable = false)
    private Integer maxPlayers ;

    @Enumerated(EnumType.STRING)
    private LeagueVisibility visibility;

    @Formula("(select count(ul.player_id) from user_leagues ul where ul.league_id = id)")
    private Integer miembrosCount;

    @OneToOne(mappedBy = "league", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Subscription subscription;

    public SubscriptionPlan getCurrentPlan() {
        return subscription != null ? subscription.getPlan() : SubscriptionPlan.FREE;
    }

    public void setName(String name) {
        this.name = (name != null) ? name.trim() : null;
    }
}