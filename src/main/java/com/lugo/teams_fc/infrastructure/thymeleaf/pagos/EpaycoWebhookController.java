package com.lugo.teams_fc.infrastructure.thymeleaf.pagos;

import com.lugo.teams_fc.application.service.services.PlanLimitsService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.ProcessedPaymentRepository;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequestMapping("/webhook")
public class EpaycoWebhookController {

    private static final Logger log = LoggerFactory.getLogger(EpaycoWebhookController.class);

    private final SubscriptionRepository subscriptionRepository;
    private final LeagueRepository leagueRepository;
    private final PlanLimitsService planLimitsService;
    private final ProcessedPaymentRepository processedPaymentRepository;
    private final UserLeagueRepository userLeagueRepository;

    @Value("${epayco.private.key}")
    private String epaycoPrivateKey;

    public EpaycoWebhookController(SubscriptionRepository subscriptionRepository,
                                   LeagueRepository leagueRepository,
                                   PlanLimitsService planLimitsService,
                                   ProcessedPaymentRepository processedPaymentRepository,
                                   UserLeagueRepository userLeagueRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.leagueRepository = leagueRepository;
        this.planLimitsService = planLimitsService;
        this.processedPaymentRepository = processedPaymentRepository;
        this.userLeagueRepository = userLeagueRepository;
    }

    @PostMapping("/epayco")
    @ResponseBody
    @Transactional
    public ResponseEntity<String> recibirNotificacion(@RequestBody Map<String, Object> payload) {
        log.info("Webhook recibido: {}", payload);

        try {
            // 1. Validar firma (MD5)
            if (!validarFirma(payload)) {
                log.warn("Firma inválida");
                return ResponseEntity.status(401).body("Firma inválida");
            }

            // 2. Verificar que el pago fue exitoso
            String codRespuesta = payload.get("cod_respuesta").toString();
            if (!"1".equals(codRespuesta)) {
                log.info("Pago no exitoso, código: {}", codRespuesta);
                return ResponseEntity.ok("Ignorado");
            }

            // 3. Obtener datos básicos
            String refPayco = payload.get("ref_payco").toString();
            String email = payload.get("email").toString();
            String producto = payload.get("producto").toString();

            // 4. IDEMPOTENCIA: evitar procesar el mismo pago dos veces
            if (processedPaymentRepository.findByTransactionId(refPayco).isPresent()) {
                log.info("Pago {} ya procesado anteriormente. Ignorado.", refPayco);
                return ResponseEntity.ok("Duplicado ignorado");
            }

            // 5. Obtener leagueId desde extra1
            String extra1 = payload.get("extra1") != null ? payload.get("extra1").toString() : null;
            if (extra1 == null) {
                log.error("No se recibió extra1 con el leagueId");
                return ResponseEntity.badRequest().body("Falta leagueId");
            }
            Long leagueId = Long.parseLong(extra1);

            // 6. Verificar que la liga existe
            League league = leagueRepository.findById(leagueId)
                    .orElseThrow(() -> new RuntimeException("Liga no encontrada: " + leagueId));

            // 7. VALIDACIÓN DE SEGURIDAD: el email del pagador debe ser administrador de la liga
            boolean isAdmin = userLeagueRepository.existsAdminByEmailAndLeagueId(leagueId, email);
            if (!isAdmin) {
                log.warn("Intento de pago para liga {} con email {} que no es administrador", leagueId, email);
                return ResponseEntity.status(403).body("Email no autorizado");
            }

            // 8. Identificar el plan comprado
            SubscriptionPlan plan = identificarPlan(producto);

            // 9. Obtener límites del plan desde el servicio centralizado
            PlanLimits limits = planLimitsService.getLimitsForPlan(plan);

            // 10. Obtener o crear la suscripción de la liga
            Subscription subscription = league.getSubscription();
            if (subscription == null) {
                subscription = Subscription.builder()
                        .league(league)
                        .plan(plan)
                        .status(SubscriptionStatus.ACTIVE)
                        .startDate(LocalDateTime.now())
                        .createdAt(LocalDateTime.now())
                        .build();
            } else {
                subscription.setPlan(plan);
                subscription.setStatus(SubscriptionStatus.ACTIVE);
                subscription.setUpdatedAt(LocalDateTime.now());
            }

            // 11. Configurar según el tipo de plan usando los límites reales
            if (plan == SubscriptionPlan.UNLIMITED_YEAR) {
                subscription.setMatchesAvailable(-1);
                subscription.setMaxPlayers(-1);
                subscription.setEndDate(LocalDateTime.now().plusYears(1));
            } else {
                int matchesComprados = limits.getMatchesIncluded();
                int currentMatches = subscription.getMatchesAvailable() != null ? subscription.getMatchesAvailable() : 0;

                if (limits.isAccumulatesOnUpgrade()) {
                    subscription.setMatchesAvailable(currentMatches + matchesComprados);
                } else {
                    subscription.setMatchesAvailable(matchesComprados);
                }

                subscription.setMaxPlayers(limits.getMaxPlayers());
                subscription.setEndDate(null);
            }

            subscriptionRepository.save(subscription);

            // 12. Actualizar maxPlayers en la liga
            league.setMaxPlayers(limits.getMaxPlayers());
            leagueRepository.save(league);

            // 13. Registrar pago procesado (idempotencia)
            processedPaymentRepository.save(ProcessedPayment.builder()
                    .transactionId(refPayco)
                    .leagueId(leagueId)
                    .processedAt(LocalDateTime.now())
                    .build());

            log.info("Suscripción actualizada para liga {} con plan {} (ref: {})", leagueId, plan, refPayco);
            return ResponseEntity.ok("OK");

        } catch (Exception e) {
            log.error("Error procesando webhook", e);
            return ResponseEntity.status(500).body("Error interno: " + e.getMessage());
        }
    }

    private SubscriptionPlan identificarPlan(String producto) {
        String prod = producto.toLowerCase();
        if (prod.contains("basico") && !prod.contains("plus")) {
            return SubscriptionPlan.BASIC;
        } else if (prod.contains("basico plus") || prod.contains("basic_plus")) {
            return SubscriptionPlan.BASIC_PLUS;
        } else if (prod.contains("pro")) {
            return SubscriptionPlan.PRO;
        } else if (prod.contains("elite")) {
            return SubscriptionPlan.ELITE;
        } else if (prod.contains("premium")) {
            return SubscriptionPlan.PREMIUM;
        } else if (prod.contains("unlimited")) {
            return SubscriptionPlan.UNLIMITED_YEAR;
        } else {
            throw new IllegalArgumentException("Producto no reconocido: " + producto);
        }
    }

    private boolean validarFirma(Map<String, Object> payload) {
        try {
            String firmaRecibida = (String) payload.get("signature");
            if (firmaRecibida == null) return false;

            String refPayco = (String) payload.get("ref_payco");
            String amount = payload.get("amount") != null ? payload.get("amount").toString() : "";
            String currency = (String) payload.get("currency");

            String data = epaycoPrivateKey + refPayco + amount + currency;
            String firmaCalculada = DigestUtils.md5DigestAsHex(data.getBytes());

            return firmaCalculada.equals(firmaRecibida);
        } catch (Exception e) {
            log.error("Error al validar firma", e);
            return false;
        }
    }
}