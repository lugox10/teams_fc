package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.service.services.PaymentProofService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@RequestMapping("/web/payments")
public class PaymentProofController {

    private final PaymentProofService paymentProofService;

    @PostMapping("/{matchId}/player/upload-proof")
    public String uploadPaymentProof(
            @PathVariable Long matchId,
            @RequestParam("file") MultipartFile file,
            Principal principal,
            RedirectAttributes redirect
    ) {

        String username = principal.getName(); // 🔒 viene del JWT / sesión

        if (file == null || file.isEmpty()) {
            redirect.addFlashAttribute("alertMessage", "⚠️ Debes seleccionar un comprobante");
            redirect.addFlashAttribute("alertType", "danger");
            redirect.addFlashAttribute("showToast", true);
            return "redirect:/web/player/home";
        }

        try {
            paymentProofService.uploadImmediatePayment(username, matchId, file);

            redirect.addFlashAttribute("alertMessage", "📸 Comprobante enviado. El admin lo validará pronto.");
            redirect.addFlashAttribute("alertType", "success");
            redirect.addFlashAttribute("showToast", true);

        } catch (Exception e) {
            redirect.addFlashAttribute("alertMessage", "❌ No se pudo enviar el comprobante.");
            redirect.addFlashAttribute("alertType", "danger");
            redirect.addFlashAttribute("showToast", true);
        }

        return "redirect:/web/player/home";
    }
}