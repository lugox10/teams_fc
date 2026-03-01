package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.serviceImpl.stripeService.StripeService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final LeagueRepository leagueRepository;
    private final PlanLimitsService planLimitsService;
    private final MatchRepository matchRepository;
    private final StripeService stripeService;
    private final ActiveLeagueService activeLeagueService;

    // Mapa de planes a price IDs de Stripe (deberían venir de properties o BD)
    private final Map<SubscriptionPlan, String> priceIds = Map.of(
            SubscriptionPlan.BASIC, "price_basic_id",
            SubscriptionPlan.PRO, "price_pro_id",
            SubscriptionPlan.UNLIMITED, "price_unlimited_id"
    );

    @Override
    @Transactional(readOnly = true)
    public Subscription getActiveSubscription(Long leagueId) {
        return subscriptionRepository.findByLeagueIdAndStatus(leagueId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay suscripción activa para la liga con ID: " + leagueId));
    }

    @Override
    @Transactional
    public void createInitialSubscription(Long leagueId) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        Subscription subscription = Subscription.builder()
                .league(league)
                .plan(SubscriptionPlan.FREE)
                .status(SubscriptionStatus.TRIALING)
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(30))
                .createdAt(LocalDateTime.now())
                .build();

        subscriptionRepository.save(subscription);

        // Sincronizar campos de League (temporal)
        league.setPlan(convertToLeaguePlan(SubscriptionPlan.FREE));
        league.setPlanStartDate(subscription.getStartDate());
        league.setPlanEndDate(subscription.getEndDate());
        league.setTrialEndDate(subscription.getEndDate());
        league.setMaxPlayers(planLimitsService.getLimitsForPlan(SubscriptionPlan.FREE).getMaxPlayers());
        leagueRepository.save(league);

        log.info("Suscripción inicial creada para liga: {}", leagueId);
    }

    @Override
    @Transactional
    public void upgradePlan(Long leagueId, SubscriptionPlan newPlan, String paymentMethodId) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        Subscription activeSub = getActiveSubscription(leagueId);

        try {
            // Crear o recuperar customer en Stripe
            String customerId = activeSub.getStripeCustomerId();
            if (customerId == null) {
                // Obtener email del creador de la liga (o del usuario actual)
                String email = league.getCreatedBy().getPersonalData().getEmail();
                Customer customer = stripeService.createCustomer(email, paymentMethodId);
                customerId = customer.getId();
                activeSub.setStripeCustomerId(customerId);
            }

            // Crear suscripción en Stripe
            Map<String, String> metadata = new HashMap<>();
            metadata.put("league_id", leagueId.toString());
            metadata.put("subscription_id", activeSub.getId().toString());

            String priceId = getPriceIdForPlan(newPlan);
            com.stripe.model.Subscription stripeSub = stripeService.createSubscription(
                    customerId, priceId, paymentMethodId, metadata);

            // Actualizar suscripción local
            activeSub.setPlan(newPlan);
            activeSub.setStripeSubscriptionId(stripeSub.getId());
            activeSub.setStatus(SubscriptionStatus.ACTIVE);
            activeSub.setStartDate(LocalDateTime.now());
            activeSub.setEndDate(LocalDateTime.now().plusMonths(1)); // Ajustar según período real
            activeSub.setUpdatedAt(LocalDateTime.now());
            subscriptionRepository.save(activeSub);

            // Sincronizar League (temporal)
            league.setPlan(convertToLeaguePlan(newPlan));
            league.setMaxPlayers(planLimitsService.getLimitsForPlan(newPlan).getMaxPlayers());
            league.setPlanStartDate(activeSub.getStartDate());
            league.setPlanEndDate(activeSub.getEndDate());
            league.setStripeCustomerId(customerId);
            league.setStripeSubscriptionId(stripeSub.getId());
            leagueRepository.save(league);

            log.info("Plan actualizado a {} para liga {}", newPlan, leagueId);
        } catch (StripeException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al procesar pago: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void cancelSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));

        // Cancelar en Stripe si existe
        if (subscription.getStripeSubscriptionId() != null) {
            try {
                stripeService.cancelSubscription(subscription.getStripeSubscriptionId());
            } catch (StripeException e) {
                log.error("Error cancelando suscripción en Stripe: {}", e.getMessage());
                // Podrías lanzar excepción o solo loguear
            }
        }

        subscription.setStatus(SubscriptionStatus.CANCELED);
        subscription.setEndDate(LocalDateTime.now());
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

        // Sincronizar League (pasar a FREE)
        League league = subscription.getLeague();
        league.setPlan(LeaguePlan.FREE);
        league.setMaxPlayers(planLimitsService.getLimitsForPlan(SubscriptionPlan.FREE).getMaxPlayers());
        leagueRepository.save(league);

        log.info("Suscripción {} cancelada", subscriptionId);
    }

    @Override
    public Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId) {
        return subscriptionRepository.findByStripeSubscriptionId(stripeSubscriptionId);
    }

    private LeaguePlan convertToLeaguePlan(SubscriptionPlan plan) {
        switch (plan) {
            case FREE: return LeaguePlan.FREE;
            case BASIC: return LeaguePlan.BASSIC;
            case PRO: return LeaguePlan.PREMIUM;
            case UNLIMITED: return LeaguePlan.ILIMITED;
            default: throw new IllegalArgumentException("Plan no mapeable: " + plan);
        }
    }

    private String getPriceIdForPlan(SubscriptionPlan plan) {
        if (plan == SubscriptionPlan.FREE) {
            throw new IllegalArgumentException("FREE no tiene price ID");
        }
        String priceId = priceIds.get(plan);
        if (priceId == null) {
            throw new IllegalArgumentException("Price ID no configurado para: " + plan);
        }
        return priceId;
    }

    @Override
    public MatchQuotaInfo getMatchQuotaInfo(Long leagueId, LocalDate referenceDate) {
        Subscription activeSub = getActiveSubscription(leagueId);
        PlanLimits limits = planLimitsService.getLimitsForPlan(activeSub.getPlan());

        LocalDate primerDiaMes = referenceDate.withDayOfMonth(1);
        LocalDate ultimoDiaMes = referenceDate.withDayOfMonth(referenceDate.lengthOfMonth());

        long usedMatches = matchRepository.countByLeagueIdAndFechaBetweenAndEstadoNot(
                leagueId, primerDiaMes, ultimoDiaMes, EstadoEncuentro.CANCELADO);

        int maxMatches = limits.getMaxMatchesPerMonth();
        int remaining = maxMatches == Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) (maxMatches - usedMatches);

        return new MatchQuotaInfo(maxMatches, (int) usedMatches, remaining);
    }
}