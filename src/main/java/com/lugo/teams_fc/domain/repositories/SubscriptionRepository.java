package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.domain.model.Subscription;
import com.lugo.teams_fc.domain.model.SubscriptionStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository {
    Subscription save(Subscription subscription);
    Optional<Subscription> findById(Long id);
    List<Subscription> findAll();
    void deleteById(Long id);

    // Métodos específicos
    Optional<Subscription> findByLeagueIdAndStatus(Long leagueId, SubscriptionStatus status);
    List<Subscription> findByLeagueId(Long leagueId);
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);
    Optional<Subscription> findByGatewaySubscriptionId(String gatewaySubscriptionId);

}