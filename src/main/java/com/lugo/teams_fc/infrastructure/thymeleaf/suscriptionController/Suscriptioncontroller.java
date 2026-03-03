package com.lugo.teams_fc.infrastructure.thymeleaf.suscriptionController;

import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/subscription")
public class Suscriptioncontroller {

    private static final Logger log = LoggerFactory.getLogger(Suscriptioncontroller.class);

    private final SubscriptionService subscriptionService;
    private final MatchService matchService;

    @Value("${stripe.webhook.secret}")
    private String stripeWebhookSecret;

    // Opcional: secreto para ePayco si lo usas
    // @Value("${epayco.webhook.secret}")
    // private String epaycoWebhookSecret;

    public Suscriptioncontroller(SubscriptionService subscriptionService, MatchService matchService) {
        this.subscriptionService = subscriptionService;
        this.matchService = matchService;
    }

    @PostMapping("/league/{leagueId}/upgrade")
    public String upgradePlan(@PathVariable Long leagueId,
                              @RequestParam SubscriptionPlan newPlan,
                              @RequestParam String paymentMethodId,
                              @RequestParam String gateway, // "stripe" o "epayco"
                              RedirectAttributes redirectAttributes) {
        try {
            subscriptionService.upgradePlan(leagueId, newPlan, paymentMethodId, gateway);
            redirectAttributes.addFlashAttribute("success", "Plan actualizado correctamente");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/web/league/mi-liga";
    }

    @PostMapping("/stripe/webhook")
    public ResponseEntity<String> handleStripeWebhook(@RequestBody String payload,
                                                      @RequestHeader("Stripe-Signature") String sigHeader) {
        try {
            Event event = Webhook.constructEvent(payload, sigHeader, stripeWebhookSecret);
            subscriptionService.handleStripeEvent(event);
            return ResponseEntity.ok().build();
        } catch (SignatureVerificationException e) {
            log.error("Firma de webhook inválida", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid signature");
        } catch (Exception e) {
            log.error("Error procesando webhook de Stripe", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @PostMapping("/epayco/webhook")
    public ResponseEntity<String> handleEpaycoWebhook(@RequestBody String payload,
                                                      @RequestHeader("X-Event-Key") String eventKey) {
        try {
            // Aquí puedes verificar la firma si ePayco lo requiere (consultar documentación)
            subscriptionService.handleEpaycoEvent(payload, eventKey);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error procesando webhook de ePayco", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("/matches/info")
    public String verInfoPartidos(Model model) {
        try {
            LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague(LocalDate.now());
            model.addAttribute("info", info);
        } catch (Exception e) {
            model.addAttribute("error", "Error al cargar información de partidos: " + e.getMessage());
        }
        return "league/matches-info";
    }
}