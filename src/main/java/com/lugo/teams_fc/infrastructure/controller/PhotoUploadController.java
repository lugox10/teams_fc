package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;

@RestController
@RequestMapping("/photos")
public class PhotoUploadController {

    private final PlayerService playerService;

    @Value("${upload.dir:src/main/resources/static/uploads}")
    private String uploadDir;

    public PhotoUploadController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadPhoto(@RequestParam("file") MultipartFile file,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Validar si el archivo es válido
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body("Archivo vacío");
            }

            // Generar nombre único del archivo
            String filename = System.currentTimeMillis() + "_" + StringUtils.cleanPath(file.getOriginalFilename());

            // Ruta completa
            Path path = Paths.get(uploadDir, filename);
            Files.createDirectories(path.getParent()); // Asegura la carpeta

            // Guardar archivo
            Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);

            // Guardar ruta en el jugador
            var playerOpt = playerService.findByUsername (userDetails.getUsername());
            if (playerOpt.isPresent()) {
                var playerDto = playerOpt.get().withPhoto("/uploads/" + filename);
                playerService.save(playerDto);
                return ResponseEntity.ok("Foto subida correctamente");
            }

            return ResponseEntity.notFound().build();

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Error al subir el archivo");
        }
    }
}
