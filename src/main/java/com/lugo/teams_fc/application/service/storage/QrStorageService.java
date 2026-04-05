package com.lugo.teams_fc.application.service.storage;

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
    private static final String QR_BASE_DIR = "qr";
    private static final String WEB_PREFIX = "/uploads/";

    private final FileStorageService fileStorageService;

    public QrStorageService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * Sube o actualiza el QR de una liga específica.
     * @param leagueId ID de la liga (no nulo)
     * @param file Archivo QR
     * @return Ruta web del QR guardado
     */
    public String uploadQrForLeague(Long leagueId, MultipartFile file) throws IOException {
        if (leagueId == null) {
            throw new IllegalArgumentException("El ID de la liga no puede ser nulo");
        }
        deleteExistingQrForLeague(leagueId);

        String subDir = QR_BASE_DIR + "/liga_" + leagueId;
        String filename = "qr_liga_" + leagueId + "_" + System.currentTimeMillis()
                + "_" + UUID.randomUUID().toString().substring(0, 8);

        String relativePath = fileStorageService.guardarArchivo(file, subDir, filename);
        String webPath = WEB_PREFIX + relativePath.replace("\\", "/");

        log.info("✅ QR actualizado para liga {} → {}", leagueId, webPath);
        return webPath;
    }

    /**
     * Obtiene la ruta web del QR de una liga específica.
     * @param leagueId ID de la liga
     * @return Ruta web o null si no existe
     */
    public String getQrPathForLeague(Long leagueId) {
        if (leagueId == null) return null;
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_BASE_DIR, "liga_" + leagueId);
        if (!Files.exists(dir)) return null;

        try {
            return Files.list(dir)
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparingLong(this::lastModified))
                    .map(p -> WEB_PREFIX + QR_BASE_DIR + "/liga_" + leagueId + "/" + p.getFileName())
                    .map(path -> path.replace("\\", "/"))
                    .orElse(null);
        } catch (IOException e) {
            log.error("❌ Error leyendo QR para liga {}", leagueId, e);
            return null;
        }
    }

    /**
     * Obtiene la fecha de la última actualización del QR de una liga.
     */
    public LocalDateTime getQrUpdatedAtForLeague(Long leagueId) {
        if (leagueId == null) return null;
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_BASE_DIR, "liga_" + leagueId);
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
            log.error("❌ Error leyendo fecha QR para liga {}", leagueId, e);
            return null;
        }
    }

    /**
     * Elimina el QR anterior de una liga específica.
     */
    private void deleteExistingQrForLeague(Long leagueId) {
        Path dir = Paths.get(fileStorageService.getBaseDir(), QR_BASE_DIR, "liga_" + leagueId);
        if (!Files.exists(dir)) return;

        try {
            Files.list(dir)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        String relative = QR_BASE_DIR + "/liga_" + leagueId + "/" + file.getFileName();
                        fileStorageService.borrarArchivo(relative);
                        log.info("🗑️ QR anterior borrado para liga {}: {}", leagueId, file.getFileName());
                    });
        } catch (IOException e) {
            log.warn("⚠️ No se pudo limpiar QR anterior para liga {}", leagueId, e);
        }
    }

    private long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }
}