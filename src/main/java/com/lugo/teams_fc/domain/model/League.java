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

    // --- Nuevos campos ---
    @Column(name = "logo_path")
    private String logoPath;  // ruta del archivo de logo

    @Column(name = "max_players", nullable = false)
    private Integer maxPlayers = 60;

    // --- Visibilidad (para fase 2) ---
    @Enumerated(EnumType.STRING)
    private LeagueVisibility visibility;

    // --- Monetización (fase 2) ---
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaguePlan plan = LeaguePlan.FREE;

    @Column(name = "plan_start_date")
    private LocalDateTime planStartDate;

    @Column(name = "plan_end_date")
    private LocalDateTime planEndDate;

    @Column(name = "stripe_customer_id")
    private String stripeCustomerId;

    @Column(name = "stripe_subscription_id")
    private String stripeSubscriptionId;

    @Column(name = "is_trial")
    private boolean isTrial;

    @Column(name = "trial_end_date")
    private LocalDateTime trialEndDate;

    @Formula("(select count(ul.player_id) from user_leagues ul where ul.league_id = id)")
    private Integer miembrosCount;
}