package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.storage.QrStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/web/adminHome/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminQrController {

    private final QrStorageService qrStorageService;
    private final ActiveLeagueService activeLeagueService; // 🔥 inyectar


    /**
     * SUBE / REEMPLAZA el QR de la liga del administrador actual
     */
    @PostMapping("/upload-qr")
    public String uploadQr(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes ra
    ) {
        try {
            // Obtener la liga actual del administrador autenticado
            Long leagueId = activeLeagueService.getCurrentLeagueId();
            if (leagueId == null) {
                ra.addFlashAttribute("error", "⚠️ No tienes una liga asociada. Contacta con soporte.");
                return "redirect:/web/adminHome/admin/panel";
            }

            if (file.isEmpty()) {
                ra.addFlashAttribute("error", "⚠️ Debes seleccionar una imagen");
                return "redirect:/web/adminHome/admin/panel";
            }

            if (!file.getContentType().startsWith("image/")) {
                ra.addFlashAttribute("error", "❌ El archivo debe ser una imagen");
                return "redirect:/web/adminHome/admin/panel";
            }

            // Subir QR específico de la liga
            qrStorageService.uploadQrForLeague(leagueId, file);

            ra.addFlashAttribute("success", "✅ QR de pago actualizado correctamente para tu liga");

        } catch (Exception e) {
            ra.addFlashAttribute("error", "❌ Error al subir QR: " + e.getMessage());
        }

        return "redirect:/web/adminHome/admin/panel";
    }
}