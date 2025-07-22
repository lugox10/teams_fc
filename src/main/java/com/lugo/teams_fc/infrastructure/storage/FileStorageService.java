package com.lugo.teams_fc.infrastructure.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;

@Service
public class FileStorageService {

    @Value("${upload.dir:uploads/canchas}")
    private String baseUploadPath;

    public String guardarArchivo(MultipartFile file, String prefix) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Archivo vacío");
        }

        String filename = prefix + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path ruta = Paths.get(baseUploadPath).toAbsolutePath().normalize();
        Files.createDirectories(ruta);

        Path destino = ruta.resolve(filename);
        Files.copy(file.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

        return filename;
    }

    public Path getRutaAbsoluta(String nombreArchivo) {
        return Paths.get(baseUploadPath).resolve(nombreArchivo).toAbsolutePath().normalize();
    }
}
