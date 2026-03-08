package com.lugo.teams_fc.infrastructure.thymeleaf.pagos;

import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.LeagueRepository;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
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
    private final PlanLimitsService planLimitsService;  // ✅ Inyectamos el servicio

    @Value("${epayco.private.key}")
    private String epaycoPrivateKey;

    public EpaycoWebhookController(SubscriptionRepository subscriptionRepository,
                                   LeagueRepository leagueRepository,
                                   PlanLimitsService planLimitsService) {  // ✅ Añadido al constructor
        this.subscriptionRepository = subscriptionRepository;
        this.leagueRepository = leagueRepository;
        this.planLimitsService = planLimitsService;
    }

    @PostMapping("/epayco")
    @ResponseBody
    public ResponseEntity<String> recibirNotificacion(@RequestBody Map<String, Object> payload) {
        log.info("Webhook recibido: {}", payload);

        try {
            // 1. Validar firma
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

            // 3. Obtener datos
            String email = payload.get("email").toString();
            String producto = payload.get("producto").toString();
            String refPayco = payload.get("ref_payco").toString();

            // 4. Obtener el leagueId desde extra1
            String extra1 = payload.get("extra1") != null ? payload.get("extra1").toString() : null;
            if (extra1 == null) {
                log.error("No se recibió extra1 con el leagueId");
                return ResponseEntity.badRequest().body("Falta leagueId");
            }
            Long leagueId = Long.parseLong(extra1);

            // 5. Buscar la liga
            League league = leagueRepository.findById(leagueId)
                    .orElseThrow(() -> new RuntimeException("Liga no encontrada: " + leagueId));

            // 6. Identificar el plan comprado
            SubscriptionPlan plan = identificarPlan(producto);

            // 7. Obtener límites del plan desde el servicio centralizado
            PlanLimits limits = planLimitsService.getLimitsForPlan(plan);

            // 8. Obtener o crear la suscripción de la liga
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

            // 9. Configurar según el tipo de plan usando los límites reales
            if (plan == SubscriptionPlan.UNLIMITED_YEAR) {
                subscription.setMatchesAvailable(-1);
                subscription.setMaxPlayers(-1);
                subscription.setEndDate(LocalDateTime.now().plusYears(1));
            } else {
                // Para planes por partido: sumar los partidos incluidos según el plan
                int matchesComprados = limits.getMatchesIncluded(); // ✅ Usamos el valor real del plan
                int currentMatches = subscription.getMatchesAvailable() != null ? subscription.getMatchesAvailable() : 0;

                // Si el plan acumula (accumulatesOnUpgrade), sumamos; si no, reemplazamos
                if (limits.isAccumulatesOnUpgrade()) {
                    subscription.setMatchesAvailable(currentMatches + matchesComprados);
                } else {
                    subscription.setMatchesAvailable(matchesComprados);
                }

                // Establecer el máximo de jugadores según el plan (no se acumula, se reemplaza)
                subscription.setMaxPlayers(limits.getMaxPlayers());
            }

            subscriptionRepository.save(subscription);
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