package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/web/admin/payments")
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final FileStorageService fileStorageService;

    public AdminPaymentController(PaymentService paymentService, FileStorageService fileStorageService) {
        this.paymentService = paymentService;
        this.fileStorageService = fileStorageService;
    }

    // =========================
    // Helper: redirect si no hay match
    // =========================
    private String redirectIfNoMatch(Long matchId, RedirectAttributes redirectAttributes) {
        if (!paymentService.hayEncuentro(matchId)) {
            redirectAttributes.addFlashAttribute("info", "No existe el encuentro especificado.");
            return "redirect:/web/adminHome/admin/panel";
        }
        return null;
    }

    // =========================
    // Página de pagos del encuentro
    // =========================
    @GetMapping("/{matchId}")
    public String showPaymentPage(@PathVariable Long matchId, Model model, RedirectAttributes redirectAttributes) {
        if (redirectIfNoMatch(matchId, redirectAttributes) != null)
            return redirectIfNoMatch(matchId, redirectAttributes);

        MatchPaymentDTO dto = paymentService.getPaymentStatus(matchId);
        model.addAttribute("matchPayment", dto);
        return "payments/paymentPage";
    }

    // =========================
    // Subir QR desde admin - ahora usa FileStorageService y guarda en /uploads/qr/...
    // =========================
    @PostMapping("/{matchId}/qr")
    public String uploadQrThymeleaf(@PathVariable Long matchId,
                                    @RequestParam("file") MultipartFile file,
                                    RedirectAttributes redirectAttributes) {
        if (redirectIfNoMatch(matchId, redirectAttributes) != null)
            return redirectIfNoMatch(matchId, redirectAttributes);

        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Por favor seleccioná un archivo válido.");
            return "redirect:/web/admin/payments/" + matchId;
        }

        try {
            // nombre único y ordenado
            String nombreDeseado = "match-" + matchId + "-" + System.currentTimeMillis();
            // guardo en uploads/qr/... devuelve "qr/<fileName.ext>"
            String rutaRelativa = fileStorageService.guardarArchivo(file, "qr", nombreDeseado);

            // ruta pública que servirá WebConfig (/uploads/** -> filesystem)
            String publicPath = "/uploads/" + rutaRelativa; // ej: /uploads/qr/match-1-164233.jpg

            // actualizo la entidad Match con la ruta pública
            paymentService.updateQr(matchId, publicPath);

            redirectAttributes.addFlashAttribute("success", "QR actualizado correctamente.");
        } catch (IOException ex) {
            ex.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar el archivo: " + ex.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Error inesperado: " + e.getMessage());
        }

        return "redirect:/web/admin/payments/" + matchId;
    }

    // =========================
    // Actualizar estado de pago de jugador (igual que antes)
    // =========================
    @PostMapping("/{matchId}/player/{username}")
    public String updatePlayerPaymentThymeleaf(
            @PathVariable Long matchId,
            @PathVariable String username,
            @RequestParam(required = false) boolean pagoInmediato,
            @RequestParam(required = false) boolean pagaraDespues,
            @RequestParam(required = false) boolean confirmado,
            RedirectAttributes redirectAttributes
    ) {
        if (redirectIfNoMatch(matchId, redirectAttributes) != null)
            return redirectIfNoMatch(matchId, redirectAttributes);

        paymentService.updatePlayerPayment(matchId, username, pagoInmediato, pagaraDespues, confirmado);
        return "redirect:/web/admin/payments/" + matchId;
    }
}
