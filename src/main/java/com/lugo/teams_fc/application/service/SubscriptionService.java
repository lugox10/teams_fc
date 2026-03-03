package com.lugo.teams_fc.application.service;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.domain.model.LeaguePlan;
import com.lugo.teams_fc.domain.model.Subscription;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import com.stripe.model.Event;

import java.time.LocalDate;
import java.util.Optional;

public interface SubscriptionService {
    Subscription getActiveSubscription(Long leagueId);
    void createInitialSubscription(Long leagueId);
    void upgradePlan(Long leagueId, SubscriptionPlan newPlan, String paymentMethodId, String gatewayName);
    void cancelSubscription(Long subscriptionId);
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);
    MatchQuotaInfo getMatchQuotaInfo(Long leagueId, LocalDate referenceDate);
    void handleStripeEvent(Event event);
    void handleEpaycoEvent(String payload, String eventKey);

    void updatePlan(Long id, LeaguePlan nuevoPlan);
}