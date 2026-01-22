package com.lugo.teams_fc.application.service.serviceImpl.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.UUID;

@Service
public class QrStorageService {

    private static final Logger log = LoggerFactory.getLogger(QrStorageService.class);

    /** Subdirectorio relativo a uploads/ */
    private static final String QR_SUB_DIR = "qr/global";

    /** Prefijo WEB que Spring sirve */
    private static final String WEB_PREFIX = "/uploads/";

    private final FileStorageService fileStorageService;

    public QrStorageService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * Sube / reemplaza el QR GLOBAL
     */
    public String uploadGlobalQr(MultipartFile file) throws IOException {

        deleteExistingGlobalQr();

        String filename = "qr_global_" + System.currentTimeMillis()
                + "_" + UUID.randomUUID().toString().substring(0, 8);

        // guarda en filesystem → devuelve path RELATIVO
        String relativePath = fileStorageService.guardarArchivo(
                file,
                QR_SUB_DIR,
                filename
        );

        String webPath = WEB_PREFIX + relativePath.replace("\\", "/");

        log.info("✅ QR GLOBAL actualizado → {}", webPath);
        return webPath;
    }

    /**
     * Obtiene el QR GLOBAL actual (ruta WEB)
     */
    public String getGlobalQrPath() {
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_SUB_DIR);

        if (!Files.exists(dir)) return null;

        try {
            return Files.list(dir)
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparingLong(this::lastModified))
                    .map(p -> WEB_PREFIX + QR_SUB_DIR + "/" + p.getFileName())
                    .map(path -> path.replace("\\", "/"))
                    .orElse(null);

        } catch (IOException e) {
            log.error("❌ Error leyendo QR GLOBAL", e);
            return null;
        }
    }

    /**
     * Borra QR GLOBAL anterior
     */
    private void deleteExistingGlobalQr() {
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_SUB_DIR);

        if (!Files.exists(dir)) return;

        try {
            Files.list(dir)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        String relative = QR_SUB_DIR + "/" + file.getFileName();
                        fileStorageService.borrarArchivo(relative);
                        log.info("🗑️ QR GLOBAL anterior borrado: {}", file.getFileName());
                    });

        } catch (IOException e) {
            log.warn("⚠️ No se pudo limpiar QR GLOBAL anterior", e);
        }
    }

    private long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    public LocalDateTime getGlobalQrUpdatedAt() {
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_SUB_DIR);

        if (!Files.exists(dir)) return null;

        try {
            return Files.list(dir)
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparingLong(this::lastModified))
                    .map(p -> {
                        try {
                            return LocalDateTime.ofInstant(
                                    Files.getLastModifiedTime(p).toInstant(),
                                    ZoneId.systemDefault()
                            );
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .orElse(null);

        } catch (IOException e) {
            log.error("❌ Error leyendo QR GLOBAL", e);
            return null;
        }
    }

}
