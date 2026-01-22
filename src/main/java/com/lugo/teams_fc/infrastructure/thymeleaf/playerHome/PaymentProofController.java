package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.service.PaymentProofService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/web/payments")
public class PaymentProofController {

    private final PaymentProofService paymentProofService;

    @PostMapping("/{matchId}/player/upload-proof")
    public String uploadPaymentProof(
            @PathVariable Long matchId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("username") String username,
            RedirectAttributes redirect
    ) {

        if (file == null || file.isEmpty()) {
            redirect.addFlashAttribute(
                    "flash_error",
                    "⚠️ Debes seleccionar un comprobante"
            );
            return "redirect:/web/player/home";
        }

        try {
            paymentProofService.uploadImmediatePayment(username, matchId, file);

            redirect.addFlashAttribute(
                    "flash_success",
                    "📸 Comprobante enviado. El admin lo validará pronto."
            );

        } catch (Exception e) {
            redirect.addFlashAttribute(
                    "flash_error",
                    "❌ No se pudo enviar el comprobante. Intenta nuevamente."
            );
        }

        return "redirect:/web/player/home";
    }
}