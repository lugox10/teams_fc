package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.serviceImpl.storage.QrStorageService;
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

    /**
     * SUBE / REEMPLAZA el QR GLOBAL y vuelve al panel admin
     */
    @PostMapping("/upload-qr")
    public String uploadGlobalQr(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes ra
    ) {
        try {
            if (file.isEmpty()) {
                ra.addFlashAttribute("error", "⚠️ Debes seleccionar una imagen");
                return "redirect:/web/adminHome/admin/panel";
            }

            if (!file.getContentType().startsWith("image/")) {
                ra.addFlashAttribute("error", "❌ El archivo debe ser una imagen");
                return "redirect:/web/adminHome/admin/panel";
            }

            qrStorageService.uploadGlobalQr(file);

            ra.addFlashAttribute("success", "✅ QR de pago actualizado correctamente");

        } catch (Exception e) {
            ra.addFlashAttribute("error", "❌ Error al subir QR: " + e.getMessage());
        }

        return "redirect:/web/adminHome/admin/panel";
    }
}
