package com.lugo.teams_fc.infrastructure.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;

@Service
public class FileStorageService {

    @Value("${upload.dir:uploads}") // por defecto a /uploads si no está definido
    private String baseDir;

    public String guardarArchivo(MultipartFile file, String subcarpeta, String nombreDeseado) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }

        String extension = Optional.ofNullable(file.getOriginalFilename())
                .filter(f -> f.contains("."))
                .map(f -> f.substring(f.lastIndexOf(".")))
                .orElse(".jpg");

        String nombreFinal = nombreDeseado + extension;

        // OJO ACÁ: creamos path real y logueamos
        Path destinoDir = Paths.get(baseDir, subcarpeta).toAbsolutePath().normalize();
        System.out.println("📂 Creando carpeta en: " + destinoDir);  // <--- ESTE LOG

        Files.createDirectories(destinoDir);

        Path destinoFinal = destinoDir.resolve(nombreFinal);
        System.out.println("📄 Guardando archivo en: " + destinoFinal);  // <--- Y ESTE

        Files.copy(file.getInputStream(), destinoFinal, StandardCopyOption.REPLACE_EXISTING);

        return subcarpeta + "/" + nombreFinal;

    }
    static {
        System.out.println("🚨 FileStorageService cargado - alguien lo está usando");
    }

}