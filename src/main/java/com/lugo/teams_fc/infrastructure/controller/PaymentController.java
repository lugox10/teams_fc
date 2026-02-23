package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchPaymentDTO;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping ("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping ("/{matchId}")
    public MatchPaymentDTO getPayment(@PathVariable Long matchId) {
        return paymentService.getPaymentStatus(matchId);
    }

    @PostMapping ("/{matchId}/qr")
    public void uploadQr(@PathVariable Long matchId, @RequestParam("filePath") String rutaQR) {
        paymentService.updateQr(matchId, rutaQR);
    }

    @PostMapping("/{matchId}/player/{username}")
    public void updatePlayerPayment(
            @PathVariable Long matchId,
            @PathVariable String username,
            @RequestParam boolean pagoInmediato,
            @RequestParam boolean pagaraDespues,
            @RequestParam boolean confirmado
    ) {
        paymentService.updatePlayerPayment(matchId, username, pagoInmediato, pagaraDespues, confirmado);
    }
}
