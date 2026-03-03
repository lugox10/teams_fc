package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.Subscription;
import com.lugo.teams_fc.domain.model.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DataSubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByLeagueIdAndStatus(Long leagueId, SubscriptionStatus status);
    List<Subscription> findByLeagueId(Long leagueId);
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);

    Optional<Subscription> findByGatewaySubscriptionId(String gatewaySubscriptionId);
}