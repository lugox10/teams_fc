package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.service.serviceImpl.storage.QrStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/web/admin/qr")
public class AdminQrController {

    private final QrStorageService qrStorageService;

    public AdminQrController(QrStorageService qrStorageService) {
        this.qrStorageService = qrStorageService;
    }

    @PostMapping("/upload/{matchId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseBody
    public ResponseEntity<?> uploadQr(@PathVariable Long matchId,
                                      @RequestParam("file") MultipartFile file,
                                      RedirectAttributes ra) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body("El archivo está vacío");
            }

            // Validar que sea una imagen
            if (!file.getContentType().startsWith("image/")) {
                return ResponseEntity.badRequest().body("El archivo debe ser una imagen");
            }

            // Subir el QR
            String qrPath = qrStorageService.uploadQrForMatch(matchId, file);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "QR actualizado correctamente");
            response.put("qrPath", qrPath);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al subir el QR: " + e.getMessage());
        }
    }

    @DeleteMapping("/delete/{matchId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseBody
    public ResponseEntity<?> deleteQr(@PathVariable Long matchId) {
        try {
            boolean deleted = qrStorageService.deleteMatchQr(matchId);

            if (deleted) {
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "QR borrado correctamente"
                ));
            } else {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "No se encontró QR para borrar"
                ));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Error al borrar el QR: " + e.getMessage()
                    ));
        }
    }
}