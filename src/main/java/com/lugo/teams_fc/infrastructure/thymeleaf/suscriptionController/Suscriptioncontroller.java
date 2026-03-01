package com.lugo.teams_fc.infrastructure.thymeleaf.suscriptionController;

import com.lugo.teams_fc.application.service.SubscriptionService;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/subscription") // Opcional, para agrupar rutas
public class Suscriptioncontroller {

    private final SubscriptionService subscriptionService;

    public Suscriptioncontroller(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping("/league/{leagueId}/upgrade")
    public String upgradePlan(@PathVariable Long leagueId,
                              @RequestParam SubscriptionPlan newPlan,
                              @RequestParam String paymentMethodId,
                              RedirectAttributes redirectAttributes) {
        try {
            subscriptionService.upgradePlan(leagueId, newPlan, paymentMethodId);
            redirectAttributes.addFlashAttribute("success", "Plan actualizado correctamente");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/web/league/mi-liga";
    }

    @PostMapping("/stripe/webhook")
    public ResponseEntity<String> handleStripeWebhook(@RequestBody String payload,
                                                      @RequestHeader("Stripe-Signature") String sigHeader) {
        // Procesar evento (pago exitoso, fallido, cancelación)
        // Actualizar estado de suscripción y payment_history
        // Por ahora solo retornamos OK
        return ResponseEntity.ok().build(); // <-- CORRECCIÓN
    }
}