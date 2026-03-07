package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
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
    private String name;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private Player createdBy;

    @Column(name = "logo_path")
    private String logoPath;

    @Column(name = "max_players", nullable = false)
    private Integer maxPlayers = 60;

    @Enumerated(EnumType.STRING)
    private LeagueVisibility visibility;

    @Formula("(select count(ul.player_id) from user_leagues ul where ul.league_id = id)")
    private Integer miembrosCount;

    @OneToOne(mappedBy = "league", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Subscription subscription;

    public SubscriptionPlan getCurrentPlan() {
        return subscription != null ? subscription.getPlan() : SubscriptionPlan.FREE;
    }
}