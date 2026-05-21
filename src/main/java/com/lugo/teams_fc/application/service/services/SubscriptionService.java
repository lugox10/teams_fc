package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.domain.model.Subscription;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import com.stripe.model.Event;

import java.util.Optional;

public interface SubscriptionService {

    // Obtener la suscripción activa de una liga
    Subscription getActiveSubscription(Long leagueId);

    // Crear suscripción inicial (FREE) al crear una liga
    void createInitialSubscription(Long leagueId);

    // Actualizar plan (cambio de plan o recarga), con opción de acumular partidos
    void updatePlan(Long leagueId, SubscriptionPlan newPlan, boolean accumulateMatches);

    // Upgrade con pago (integración con pasarela)
    void upgradePlan(Long leagueId, SubscriptionPlan newPlan, String paymentMethodId, String gatewayName);

    // Cancelar suscripción (degradar a FREE)
    void cancelSubscription(Long subscriptionId);

    // Consumir un partido (llamado desde MatchService al crear un encuentro)
    void consumeMatch(Long leagueId);

    // Verificar si se puede agregar un jugador según el límite del plan
    boolean canAddPlayer(Long leagueId);

    // Obtener información de cuota (para UI)
    MatchQuotaInfo getMatchQuotaInfo(Long leagueId);

    // Buscar por IDs de pasarela
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);
    Optional<Subscription> findByGatewaySubscriptionId(String gatewaySubscriptionId);

    // Webhooks
    void handleStripeEvent(Event event);
    void handleEpaycoEvent(String payload, String eventKey);

}