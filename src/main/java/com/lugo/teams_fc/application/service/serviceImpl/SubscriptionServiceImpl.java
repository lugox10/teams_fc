package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final LeagueRepository leagueRepository;
    private final PlanLimitsService planLimitsService;
    private final MatchRepository matchRepository;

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
                .endDate(LocalDateTime.now().plusDays(30)) // Trial de 30 días
                .createdAt(LocalDateTime.now())
                .build();

        subscriptionRepository.save(subscription);

        // Sincronizar campos de League (temporal)
        league.setPlan(convertToLeaguePlan(SubscriptionPlan.FREE)); // Necesitas un mapper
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
        // 1. Obtener liga y suscripción activa
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        Subscription activeSub = getActiveSubscription(leagueId);

        // 2. Aquí iría la integración con Stripe (crear PaymentIntent, etc.)
        // Por ahora simulamos éxito

        // 3. Actualizar suscripción
        activeSub.setPlan(newPlan);
        activeSub.setUpdatedAt(LocalDateTime.now());
        // Si es un cambio permanente, actualizar endDate si corresponde
        subscriptionRepository.save(activeSub);

        // 4. Sincronizar campos de League
        league.setPlan(convertToLeaguePlan(newPlan));
        league.setMaxPlayers(planLimitsService.getLimitsForPlan(newPlan).getMaxPlayers());
        // Actualizar fechas si es necesario
        leagueRepository.save(league);

        log.info("Plan actualizado a {} para liga: {}", newPlan, leagueId);
    }

    @Override
    @Transactional
    public void cancelSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));

        subscription.setStatus(SubscriptionStatus.CANCELED);
        subscription.setEndDate(LocalDateTime.now());
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

        // Sincronizar League (pasar a FREE si corresponde)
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

    // Método temporal para convertir SubscriptionPlan a LeaguePlan (mientras convivan)
    private LeaguePlan convertToLeaguePlan(SubscriptionPlan plan) {
        switch (plan) {
            case FREE: return LeaguePlan.FREE;
            case BASIC: return LeaguePlan.BASSIC;
            case PRO: return LeaguePlan.PREMIUM;
            case UNLIMITED: return LeaguePlan.ILIMITED;
            default: throw new IllegalArgumentException("Plan no mapeable: " + plan);
        }
    }

    @Override
    public MatchQuotaInfo getMatchQuotaInfo(Long leagueId, LocalDate referenceDate) {
        // Obtener suscripción activa
        Subscription activeSub = getActiveSubscription(leagueId);
        PlanLimits limits = planLimitsService.getLimitsForPlan(activeSub.getPlan());

        // Calcular primer y último día del mes de referenceDate
        LocalDate primerDiaMes = referenceDate.withDayOfMonth(1);
        LocalDate ultimoDiaMes = referenceDate.withDayOfMonth(referenceDate.lengthOfMonth());

        // Contar partidos en ese mes (excluyendo cancelados)
        long usedMatches = matchRepository.countByLeagueIdAndFechaBetweenAndEstadoNot(
                leagueId, primerDiaMes, ultimoDiaMes, EstadoEncuentro.CANCELADO);

        int maxMatches = limits.getMaxMatchesPerMonth();
        int remaining = maxMatches == Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) (maxMatches - usedMatches);

        return new MatchQuotaInfo(maxMatches, (int) usedMatches, remaining);
    }
}