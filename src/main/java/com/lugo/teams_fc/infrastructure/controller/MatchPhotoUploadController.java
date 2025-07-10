package com.lugo.teams_fc.infrastructure.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@RestController
@RequestMapping ("/photos/match")
public class MatchPhotoUploadController {

    @Value ("${upload.dir:src/main/resources/static/uploads/canchas}")
    private String uploadDir;

    @PostMapping ("/upload")
    public ResponseEntity<String> subirFotoDeCancha(@RequestParam ("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("⚠ El archivo está vacío");
        }

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String filename = "cancha_" + System.currentTimeMillis() + "_" + originalFilename;

        try {
            Path path = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(path);
            Path filePath = path.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            return ResponseEntity.ok("/uploads/canchas/" + filename);

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("❌ Error al guardar imagen");
        }
    }
}
