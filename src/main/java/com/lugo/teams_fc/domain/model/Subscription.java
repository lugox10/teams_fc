package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_id", nullable = false, unique = true)
    private League league;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_gateway")
    private PaymentGateway paymentGateway;

    @Column(name = "gateway_customer_id")
    private String gatewayCustomerId;

    @Column(name = "gateway_subscription_id")
    private String gatewaySubscriptionId;

    @Column(name = "matches_available", nullable = true)
    private Integer matchesAvailable; // -1 => ilimitado

    @Column(name = "max_players", nullable = true)
    private Integer maxPlayers; // -1 => ilimitado

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "is_trial")
    private Boolean isTrial;

    @Column(name = "trial_end_date")
    private LocalDateTime trialEndDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;




    // helpers convenience
    public boolean isUnlimited() {
        return (matchesAvailable != null && matchesAvailable == -1) && (maxPlayers != null && maxPlayers == -1);
    }
}