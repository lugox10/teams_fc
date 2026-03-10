package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentGatewayFacade;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentRequest;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentResponse;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import com.lugo.teams_fc.security.UserDetailsImpl;
import com.stripe.model.Event;
import com.stripe.model.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final PaymentGatewayFacade paymentFacade;
    private final PaymentHistoryRepository paymentHistoryRepository;
    private final UserLeagueRepository userLeagueRepository;
    private final SubscriptionChangeLogRepository subscriptionChangeLogRepository;
    private final PlayerRepository playerRepository;

    // Mapa de price IDs por gateway y plan (deberían venir de configuración)
    private final Map<String, Map<SubscriptionPlan, String>> priceIdsByGateway = Map.of(
            "stripe", Map.of(
                    SubscriptionPlan.BASIC, "price_stripe_basic",
                    SubscriptionPlan.PRO, "price_stripe_pro",
                    SubscriptionPlan.UNLIMITED_YEAR, "price_stripe_unlimited_year"
            ),
            "epayco", Map.of(
                    SubscriptionPlan.BASIC, "plan_id_epayco_basic",
                    SubscriptionPlan.PRO, "plan_id_epayco_pro",
                    SubscriptionPlan.UNLIMITED_YEAR, "plan_id_epayco_unlimited_year"
            )
    );

    // ==================== MÉTODOS PRIVADOS AUXILIARES ====================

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

    private void actualizarLimitesEnLeague(League league, Subscription subscription) {
        if (subscription.getMaxPlayers() != null) {
            league.setMaxPlayers(subscription.getMaxPlayers());
            leagueRepository.save(league);
        }
    }

    @Transactional
    protected void downgradeToFree(Long leagueId) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));

        Optional<Subscription> existingActive = subscriptionRepository.findByLeagueIdAndStatus(leagueId, SubscriptionStatus.ACTIVE);
        if (existingActive.isPresent()) {
            Subscription sub = existingActive.get();
            PlanLimits freeLimits = planLimitsService.getLimitsForPlan(SubscriptionPlan.FREE);
            sub.setPlan(SubscriptionPlan.FREE);
            sub.setMatchesAvailable(freeLimits.getMatchesIncluded());
            sub.setMaxPlayers(freeLimits.getMaxPlayers());
            sub.setEndDate(null);
            sub.setUpdatedAt(LocalDateTime.now());
            subscriptionRepository.save(sub);

            league.setMaxPlayers(freeLimits.getMaxPlayers());
            leagueRepository.save(league);
            log.info("Suscripción existente degradada a FREE para liga {}", leagueId);
        } else {
            createInitialSubscription(leagueId);
        }
    }

    // ==================== MÉTODOS PRINCIPALES ====================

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

        PlanLimits freeLimits = planLimitsService.getLimitsForPlan(SubscriptionPlan.FREE);

        Subscription subscription = Subscription.builder()
                .league(league)
                .plan(SubscriptionPlan.FREE)
                .status(SubscriptionStatus.ACTIVE)
                .matchesAvailable(freeLimits.getMatchesIncluded())
                .maxPlayers(freeLimits.getMaxPlayers())
                .isTrial(false)
                .startDate(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();

        subscriptionRepository.save(subscription);

        league.setMaxPlayers(freeLimits.getMaxPlayers());
        leagueRepository.save(league);

        log.info("Suscripción inicial (FREE) creada para liga {}: matches={}, players={}",
                leagueId, freeLimits.getMatchesIncluded(), freeLimits.getMaxPlayers());
    }

    @Override
    @Transactional
    public void updatePlan(Long leagueId, SubscriptionPlan newPlan, boolean accumulateMatches) {
        // Buscar suscripción activa
        Subscription sub = subscriptionRepository.findByLeagueIdAndStatus(leagueId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Suscripción activa no encontrada para la liga: " + leagueId));

        // Guardar plan anterior
        SubscriptionPlan oldPlan = sub.getPlan();

        // Obtener límites del nuevo plan
        PlanLimits limits = planLimitsService.getLimitsForPlan(newPlan);

        // Actualizar según tipo de plan
        if (newPlan == SubscriptionPlan.UNLIMITED_YEAR) {
            sub.setMatchesAvailable(-1);
            sub.setMaxPlayers(-1);
            sub.setEndDate(LocalDateTime.now().plusDays(365));
        } else {
            int incomingMatches = limits.getMatchesIncluded();
            if (accumulateMatches && sub.getMatchesAvailable() != null && sub.getMatchesAvailable() != -1) {
                sub.setMatchesAvailable(sub.getMatchesAvailable() + incomingMatches);
            } else {
                sub.setMatchesAvailable(incomingMatches);
            }
            sub.setMaxPlayers(limits.getMaxPlayers());
            sub.setEndDate(null);
        }

        sub.setPlan(newPlan);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setUpdatedAt(LocalDateTime.now());

        // Guardar suscripción
        Subscription saved = subscriptionRepository.save(sub);

        // Actualizar maxPlayers en la liga si cambió
        League league = saved.getLeague();
        if (saved.getMaxPlayers() != null) {
            league.setMaxPlayers(saved.getMaxPlayers());
            leagueRepository.save(league);
        }

        // ===== REGISTRAR CAMBIO EN HISTORIAL =====
        try {
            Player currentPlayer = obtenerUsuarioActual(); // Implementa este método según tu seguridad
            SubscriptionChangeLog logEntry = SubscriptionChangeLog.builder()
                    .subscription(saved)
                    .oldPlan(oldPlan)
                    .newPlan(newPlan)
                    .changedAt(LocalDateTime.now())
                    .changedBy(currentPlayer)
                    .reason("Cambio de plan")
                    .build();
            subscriptionChangeLogRepository.save(logEntry); // Ahora sí funciona
            log.info("Cambio registrado en historial: leagueId={}, old={}, new={}", leagueId, oldPlan, newPlan);
        } catch (Exception e) {
            log.error("No se pudo registrar el cambio de plan en historial: {}", e.getMessage());
        }

        log.info("Plan actualizado: leagueId={}, newPlan={}, matchesAvailable={}, maxPlayers={}",
                leagueId, newPlan, saved.getMatchesAvailable(), saved.getMaxPlayers());
    }
    private Player obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl) {
            String username = ((UserDetailsImpl) auth.getPrincipal()).getUsername();
            return playerRepository.findByUserNameIgnoreCase(username)
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado: " + username));
        }
        throw new RuntimeException("No hay usuario autenticado");
    }
    @Override
    @Transactional
    public void consumeMatch(Long leagueId) {
        Subscription sub = getActiveSubscription(leagueId);

        Integer available = sub.getMatchesAvailable();
        if (sub.getPlan() == SubscriptionPlan.UNLIMITED_YEAR || (available != null && available == -1)) {
            return;
        }

        if (available == null || available <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Has alcanzado el límite de partidos de tu plan. Por favor, adquiere más partidos o mejora tu plan.");
        }

        sub.setMatchesAvailable(available - 1);
        sub.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(sub);

        log.info("Partido consumido. Liga {} ahora tiene {} partidos restantes", leagueId, sub.getMatchesAvailable());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canAddPlayer(Long leagueId) {
        Subscription sub = getActiveSubscription(leagueId);

        Integer maxPlayers = sub.getMaxPlayers();
        if (maxPlayers != null && maxPlayers == -1) {
            return true;
        }

        long currentPlayers = userLeagueRepository.countByLeagueId(leagueId);
        return currentPlayers < (maxPlayers == null ? Integer.MAX_VALUE : maxPlayers);
    }

    @Override
    @Transactional(readOnly = true)
    public MatchQuotaInfo getMatchQuotaInfo(Long leagueId) {
        Subscription sub = getActiveSubscription(leagueId);
        PlanLimits limits = planLimitsService.getLimitsForPlan(sub.getPlan());

        int maxMatches = limits.getMatchesIncluded();
        int remaining = sub.getMatchesAvailable() != null ? sub.getMatchesAvailable() : 0;
        int used = maxMatches - remaining;

        if (sub.getPlan() == SubscriptionPlan.UNLIMITED_YEAR) {
            maxMatches = -1;
            remaining = -1;
            used = 0;
        }

        return new MatchQuotaInfo(maxMatches, used, remaining);
    }

    @Override
    @Transactional
    public void upgradePlan(Long leagueId, SubscriptionPlan newPlan, String paymentMethodId, String gatewayName) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Liga no encontrada"));
        Subscription activeSub = getActiveSubscription(leagueId);

        // Asignar gateway si no lo tiene
        if (activeSub.getPaymentGateway() == null) {
            activeSub.setPaymentGateway(PaymentGateway.valueOf(gatewayName.toUpperCase()));
        }

        // Construir request para crear cliente (si es necesario)
        PaymentRequest customerRequest = PaymentRequest.builder()
                .customerEmail(league.getCreatedBy().getPersonalData().getEmail())
                .customerName(league.getCreatedBy().getName() + " " +
                        Optional.ofNullable(league.getCreatedBy().getLastName()).orElse(""))
                .paymentMethodId(paymentMethodId)
                .planId(getPriceIdForPlan(newPlan, gatewayName))
                .currency(gatewayName.equalsIgnoreCase("stripe") ? "USD" : "COP")
                .metadata(Map.of("leagueId", leagueId.toString(), "subscriptionId", activeSub.getId().toString()))
                .build();

        // 1. Crear o recuperar customer en la pasarela
        String customerId = activeSub.getGatewayCustomerId();
        if (customerId == null) {
            PaymentResponse customerResponse = paymentFacade.createCustomer(customerRequest, gatewayName);
            if (!customerResponse.isSuccess()) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error creando cliente en pasarela: " + customerResponse.getMessage());
            }
            customerId = customerResponse.getCustomerId();
            activeSub.setGatewayCustomerId(customerId);
            // No se usa stripeCustomerId (campo eliminado)
        }

        // 2. Crear suscripción en la pasarela
        PaymentRequest subRequest = PaymentRequest.builder()
                .customerId(customerId)
                .planId(getPriceIdForPlan(newPlan, gatewayName))
                .paymentMethodId(paymentMethodId)
                .metadata(customerRequest.getMetadata())
                .build();

        PaymentResponse subResponse = paymentFacade.createSubscription(subRequest, gatewayName);
        if (!subResponse.isSuccess()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error creando suscripción: " + subResponse.getMessage());
        }

        // 3. Actualizar suscripción local (acumulando partidos)
        updatePlan(leagueId, newPlan, true);

        // 4. Guardar IDs de la pasarela en la suscripción
        Subscription updated = getActiveSubscription(leagueId); // refrescar después del updatePlan
        updated.setGatewaySubscriptionId(subResponse.getTransactionId());
        updated.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(updated);

        log.info("Upgrade completado: liga {} a plan {} con gateway {}", leagueId, newPlan, gatewayName);
    }


    @Override
    @Transactional
    public void cancelSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));

        String gateway = subscription.getPaymentGateway() != null ? subscription.getPaymentGateway().name().toLowerCase() : null;
        String gatewaySubscriptionId = subscription.getGatewaySubscriptionId();

        // Cancelar en la pasarela si existe
        if (gateway != null && gatewaySubscriptionId != null) {
            PaymentResponse response = paymentFacade.cancelSubscription(gatewaySubscriptionId, gateway);
            if (!response.isSuccess()) {
                log.error("Error cancelando suscripción en {}: {}", gateway, response.getMessage());
                // Podemos continuar con la cancelación local aunque falle la remota
            }
        } else {
            log.warn("No se encontró ID de suscripción en la pasarela para la suscripción {}", subscriptionId);
        }

        // Marcar como cancelada localmente
        subscription.setStatus(SubscriptionStatus.CANCELED);
        subscription.setEndDate(LocalDateTime.now());
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

        // Degradar la liga a FREE (crear o actualizar suscripción FREE)
        downgradeToFree(subscription.getLeague().getId());

        log.info("Suscripción {} cancelada", subscriptionId);
    }


    @Override
    public Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId) {
        // Este método ya no tiene sentido porque no guardamos stripeSubscriptionId
        // Podemos delegar a findByGatewaySubscriptionId o devolver empty
        return findByGatewaySubscriptionId(stripeSubscriptionId);
    }

    @Override
    public Optional<Subscription> findByGatewaySubscriptionId(String gatewaySubscriptionId) {
        return subscriptionRepository.findByGatewaySubscriptionId(gatewaySubscriptionId);
    }

    // ==================== WEBHOOKS ====================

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
        BigDecimal amount = BigDecimal.valueOf(invoice.getAmountPaid()).divide(BigDecimal.valueOf(100));
        String currency = invoice.getCurrency();

        Subscription subscription = subscriptionRepository.findByGatewaySubscriptionId(subscriptionId)
                .orElse(null);
        if (subscription == null) {
            log.error("No se encontró suscripción con ID: {}", subscriptionId);
            return;
        }

        // Pasar el gateway correspondiente (STRIPE)
        registerSuccessfulPayment(subscription.getId(), amount, currency, invoice.getId(), PaymentGateway.STRIPE);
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
            downgradeToFree(subscription.getLeague().getId());
        }
    }

    @Override
    @Transactional
    public void handleEpaycoEvent(String payload, String eventKey) {
        log.info("Evento ePayco recibido: {} - payload: {}", eventKey, payload);
        // Implementar según documentación de ePayco
    }

    @Transactional
    public void registerSuccessfulPayment(Long subscriptionId, BigDecimal amount, String currency,
                                          String transactionId, PaymentGateway gateway) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suscripción no encontrada"));
        PaymentHistory history = PaymentHistory.builder()
                .subscription(subscription)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.SUCCESS)
                .gatewayTransactionId(transactionId)   // <-- renombrado
                .gateway(gateway)                       // <-- nuevo campo
                .paymentDate(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();
        paymentHistoryRepository.save(history);
        log.info("Pago registrado para suscripción {}: {} {} (tx: {})", subscriptionId, amount, currency, transactionId);
    }
}