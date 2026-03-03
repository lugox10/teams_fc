package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentGatewayFacade;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentRequest;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentResponse;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.PaymentHistoryRepository;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import com.stripe.model.Event;
import com.stripe.model.Invoice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final ActiveLeagueService activeLeagueService;
    private final PaymentGatewayFacade paymentFacade;
    private final PaymentHistoryRepository paymentHistoryRepository; // <-- AGREGADO

    // Mapa de price IDs por gateway y plan
    private final Map<String, Map<SubscriptionPlan, String>> priceIdsByGateway = Map.of(
            "stripe", Map.of(
                    SubscriptionPlan.BASIC, "price_stripe_basic",
                    SubscriptionPlan.PRO, "price_stripe_pro",
                    SubscriptionPlan.UNLIMITED, "price_stripe_unlimited"
            ),
            "epayco", Map.of(
                    SubscriptionPlan.BASIC, "plan_id_epayco_basic",
                    SubscriptionPlan.PRO, "plan_id_epayco_pro",
                    SubscriptionPlan.UNLIMITED, "plan_id_epayco_unlimited"
            )
    );

    private String getPriceIdForPlan(SubscriptionPlan plan, String gateway) {
        if (plan == SubscriptionPlan.FREE) {
            throw new IllegalArgumentException("FREE no tiene price ID");
        }
        Map<SubscriptionPlan, String> map = priceIdsByGateway.get(gateway);
        if (map == null) {
            throw new IllegalArgumentException("Gateway no soportado: " + gateway);
        }
        String priceId = map.get(plan);
        if (priceId == null) {
            throw new IllegalArgumentException("Price ID no configurado para " + plan + " en " + gateway);
        }
        return priceId;
    }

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
                .paymentGateway("stripe")
                .createdAt(LocalDateTime.now())
                .build();

        subscriptionRepository.save(subscription);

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
    public void upgradePlan(Long leagueId, SubscriptionPlan newPlan, String paymentMethodId, String gatewayName) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        Subscription activeSub = getActiveSubscription(leagueId);

        if (activeSub.getPaymentGateway() == null) {
            activeSub.setPaymentGateway(gatewayName);
        }

        PaymentRequest request = PaymentRequest.builder()
                .customerEmail(activeLeagueService.getCurrentPlayer().getPersonalData().getEmail())
                .customerName(activeLeagueService.getCurrentPlayer().getName() + " " +
                        Optional.ofNullable(activeLeagueService.getCurrentPlayer().getLastName()).orElse(""))
                .paymentMethodId(paymentMethodId)
                .planId(getPriceIdForPlan(newPlan, gatewayName))
                .currency(gatewayName.equals("stripe") ? "USD" : "COP")
                .metadata(Map.of("leagueId", leagueId.toString(), "subscriptionId", activeSub.getId().toString()))
                .build();

        String customerId = activeSub.getGatewayCustomerId();
        if (customerId == null) {
            PaymentResponse customerResponse = paymentFacade.createCustomer(request, gatewayName);
            if (!customerResponse.isSuccess()) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error creando cliente en pasarela: " + customerResponse.getMessage());
            }
            customerId = customerResponse.getCustomerId();
            activeSub.setGatewayCustomerId(customerId);
            if (gatewayName.equals("stripe")) {
                activeSub.setStripeCustomerId(customerId);
            }
        }

        PaymentRequest subRequest = PaymentRequest.builder()
                .customerId(customerId)
                .planId(getPriceIdForPlan(newPlan, gatewayName))
                .paymentMethodId(paymentMethodId)
                .metadata(request.getMetadata())
                .build();

        PaymentResponse subResponse = paymentFacade.createSubscription(subRequest, gatewayName);
        if (!subResponse.isSuccess()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error creando suscripción: " + subResponse.getMessage());
        }

        activeSub.setPlan(newPlan);
        activeSub.setGatewaySubscriptionId(subResponse.getTransactionId());
        if (gatewayName.equals("stripe")) {
            activeSub.setStripeSubscriptionId(subResponse.getTransactionId());
        }
        activeSub.setStatus(SubscriptionStatus.ACTIVE);
        activeSub.setStartDate(LocalDateTime.now());
        activeSub.setEndDate(LocalDateTime.now().plusMonths(1));
        activeSub.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(activeSub);

        league.setPlan(convertToLeaguePlan(newPlan));
        league.setMaxPlayers(planLimitsService.getLimitsForPlan(newPlan).getMaxPlayers());
        league.setPlanStartDate(activeSub.getStartDate());
        league.setPlanEndDate(activeSub.getEndDate());
        league.setStripeCustomerId(customerId);
        league.setStripeSubscriptionId(subResponse.getTransactionId());
        leagueRepository.save(league);

        log.info("Plan actualizado a {} para liga {} usando {}", newPlan, leagueId, gatewayName);
    }

    @Override
    @Transactional
    public void cancelSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));

        String gateway = subscription.getPaymentGateway();
        String gatewaySubscriptionId = subscription.getGatewaySubscriptionId();

        if (gateway != null && gatewaySubscriptionId != null) {
            PaymentResponse response = paymentFacade.cancelSubscription(gatewaySubscriptionId, gateway);
            if (!response.isSuccess()) {
                log.error("Error cancelando suscripción en {}: {}", gateway, response.getMessage());
            }
        } else if (subscription.getStripeSubscriptionId() != null) {
            log.warn("Suscripción antigua sin gateway, se usará Stripe directo (ID: {})", subscription.getStripeSubscriptionId());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Suscripción antigua no soportada. Por favor contacta a soporte.");
        } else {
            log.warn("No se encontró ID de suscripción en la pasarela para la suscripción {}", subscriptionId);
        }

        subscription.setStatus(SubscriptionStatus.CANCELED);
        subscription.setEndDate(LocalDateTime.now());
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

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

    private LeaguePlan convertToLeaguePlan(SubscriptionPlan plan) {
        switch (plan) {
            case FREE: return LeaguePlan.FREE;
            case BASIC: return LeaguePlan.BASSIC;
            case PRO: return LeaguePlan.PREMIUM;
            case UNLIMITED: return LeaguePlan.ILIMITED;
            default: throw new IllegalArgumentException("Plan no mapeable: " + plan);
        }
    }

    // ==================== Webhooks ====================

    @Override
    @Transactional
    public void handleStripeEvent(Event event) {
        switch (event.getType()) {
            case "invoice.payment_succeeded":
                handleStripePaymentSucceeded(event);
                break;
            case "customer.subscription.deleted":
                handleStripeSubscriptionDeleted(event);
                break;
            default:
                log.info("Evento Stripe no manejado: {}", event.getType());
        }
    }

    private void handleStripePaymentSucceeded(Event event) {
        Invoice invoice = (Invoice) event.getDataObjectDeserializer().getObject().orElse(null);
        if (invoice == null) {
            log.error("No se pudo deserializar la factura");
            return;
        }
        String subscriptionId = invoice.getSubscription();
        BigDecimal amount = BigDecimal.valueOf(invoice.getAmountPaid()).divide(BigDecimal.valueOf(100)); // Stripe usa centavos
        String currency = invoice.getCurrency();

        Subscription subscription = subscriptionRepository.findByGatewaySubscriptionId(subscriptionId)
                .orElse(null);
        if (subscription == null) {
            log.error("No se encontró suscripción con ID: {}", subscriptionId);
            return;
        }

        registerSuccessfulPayment(subscription.getId(), amount, currency, invoice.getId());
    }

    private void handleStripeSubscriptionDeleted(Event event) {
        com.stripe.model.Subscription stripeSub = (com.stripe.model.Subscription) event.getDataObjectDeserializer().getObject().orElse(null);
        if (stripeSub == null) return;

        Subscription subscription = subscriptionRepository.findByGatewaySubscriptionId(stripeSub.getId())
                .orElse(null);
        if (subscription != null) {
            subscription.setStatus(SubscriptionStatus.CANCELED);
            subscription.setEndDate(LocalDateTime.now());
            subscriptionRepository.save(subscription);
        }
    }

    @Override
    @Transactional
    public void handleEpaycoEvent(String payload, String eventKey) {
        log.info("Evento ePayco recibido: {} - payload: {}", eventKey, payload);
        // Aquí parsearás el JSON según documentación de ePayco
        // y luego llamarás a registerSuccessfulPayment
    }

    @Transactional
    public void registerSuccessfulPayment(Long subscriptionId, BigDecimal amount, String currency, String transactionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));
        PaymentHistory history = PaymentHistory.builder()
                .subscription(subscription)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.SUCCESS)
                .stripePaymentIntentId(transactionId) // Puedes renombrar a gatewayTransactionId después
                .paymentDate(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();
        paymentHistoryRepository.save(history);
        log.info("Pago registrado para suscripción {}: {} {}", subscriptionId, amount, currency);
    }

    @Override
    @Transactional
    public void updatePlan(Long leagueId, LeaguePlan newPlan) {
        Subscription subscription = subscriptionRepository.findByLeagueIdAndStatus(leagueId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay suscripción activa para esta liga"));

        // Convertir LeaguePlan a SubscriptionPlan
        SubscriptionPlan subscriptionPlan = convertToSubscriptionPlan(newPlan);

        // Integración con pasarela de pagos (Stripe/ePayco) iría aquí
        // (por ahora solo actualizamos en BD)

        subscription.setPlan(subscriptionPlan);
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

        // Actualizar también el plan en la tabla leagues (aunque ya debería estar igual)
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        league.setPlan(newPlan);
        leagueRepository.save(league);

        log.info("Plan actualizado a {} para liga {}", newPlan, leagueId);
    }

    private SubscriptionPlan convertToSubscriptionPlan(LeaguePlan plan) {
        switch (plan) {
            case FREE: return SubscriptionPlan.FREE;
            case BASSIC: return SubscriptionPlan.BASIC;
            case PREMIUM: return SubscriptionPlan.PRO;
            case ILIMITED: return SubscriptionPlan.UNLIMITED;
            default: throw new IllegalArgumentException("Plan no mapeable: " + plan);
        }
    }
}