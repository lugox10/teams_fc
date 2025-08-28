package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

public class AdminPaymentController {
    private final PaymentService paymentService;

    public AdminPaymentController (PaymentService paymentService) {
        this.paymentService = paymentService;
    }


    // =========================
    // Página de pagos del encuentro
    // =========================
    @GetMapping ("/{matchId}")
    public String showPaymentPage(@PathVariable Long matchId, Model model) {
        MatchPaymentDTO dto = paymentService.getPaymentStatus(matchId);
        model.addAttribute("matchPayment", dto);
        return "payments/paymentPage"; // Thymeleaf template
    }

    // =========================
    // Subir QR desde admin (form POST)
    // =========================
    @PostMapping ("/{matchId}/qr")
    public String uploadQrThymeleaf(@PathVariable Long matchId,
                                    @RequestParam ("file") MultipartFile file) throws IOException {

        // Guardar archivo en servidor (por ejemplo: /images/)
        String rutaQR = "/images/" + file.getOriginalFilename();
        file.transferTo(new File ("src/main/resources/static" + rutaQR));

        paymentService.updateQr(matchId, rutaQR);
        return "redirect:/player/payments/" + matchId;
    }

    // =========================
    // Actualizar estado de pago de jugador (form POST)
    // =========================
    @PostMapping("/{matchId}/player/{username}")
    public String updatePlayerPaymentThymeleaf(
            @PathVariable Long matchId,
            @PathVariable String username,
            @RequestParam(required = false) boolean pagoInmediato,
            @RequestParam(required = false) boolean pagaraDespues,
            @RequestParam(required = false) boolean confirmado
    ) {
        paymentService.updatePlayerPayment(matchId, username, pagoInmediato, pagaraDespues, confirmado);
        return "redirect:/player/payments/" + matchId;
    }
}

