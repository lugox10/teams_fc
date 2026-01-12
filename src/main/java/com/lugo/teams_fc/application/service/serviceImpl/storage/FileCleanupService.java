package com.lugo.teams_fc.application.service.serviceImpl.storage;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@Service
public class FileCleanupService {

    private final FileStorageService fileStorageService;

    @Value("${app.uploads.dir:uploads}")
    private String uploadsDir;

    @Value("${app.cleanup.retention.days:30}")
    private int retentionDays;

    @Value("${app.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    private final QrStorageService qrStorageService;

    // Constructor con inyección de dependencia
    public FileCleanupService(FileStorageService fileStorageService, QrStorageService qrStorageService) {
        this.fileStorageService = fileStorageService;
        this.qrStorageService = qrStorageService;
    }

    @Scheduled(cron = "0 0 2 * * 0") // Cada domingo a las 2 AM
    public void cleanupOldQrFiles() {
        try {
            qrStorageService.cleanupOldQrFiles(30); // Mantener QR por 30 días
            System.out.println("✅ Limpieza de QR antiguos completada");
        } catch (Exception e) {
            System.err.println("❌ Error limpiando QR antiguos: " + e.getMessage());
        }
    }

    /**
     * Ejecuta limpieza automática cada día a las 3 AM
     * Solo borra archivos de payments y canchas, NO de players
     */
    @Scheduled(cron = "0 0 3 * * ?") // Cada día a las 3 AM
    public void cleanupOldFiles() {
        if (!cleanupEnabled) {
            System.out.println("🧹 Limpieza de archivos deshabilitada");
            return;
        }

        try {
            System.out.println("🧹 Iniciando limpieza selectiva de archivos...");

            // Limpiar directorios específicos
            cleanupDirectory("payments");
            cleanupDirectory("canchas");
            // NOTA: NO limpiamos 'players' para mantener fotos de perfiles

            System.out.println("✅ Limpieza selectiva completada");

        } catch (Exception e) {
            System.err.println("❌ Error en limpieza de archivos: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Limpia un directorio específico manteniendo solo los archivos de los últimos X días
     */
    private void cleanupDirectory(String subDirectory) {
        try {
            Path targetDir = Paths.get(uploadsDir, subDirectory);

            if (!Files.exists(targetDir)) {
                System.out.println("ℹ️ Directorio no existe: " + targetDir);
                return;
            }

            LocalDate cutoffDate = LocalDate.now().minusDays(retentionDays);
            Date cutoff = Date.from(cutoffDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            long deletedCount = 0;

            // IMPORTANTE: Usar try-with-resources para cerrar automáticamente el stream
            try (var files = Files.list(targetDir)) {
                files.filter(Files::isRegularFile)
                        .forEach(file -> {
                            try {
                                Date lastModified = new Date(Files.getLastModifiedTime(file).toMillis());

                                if (lastModified.before(cutoff)) {
                                    // Construir la ruta relativa para usar con FileStorageService
                                    // Ejemplo: "payments/archivo.jpg"
                                    String relativePath = subDirectory + "/" + file.getFileName().toString();

                                    // Usar FileStorageService para borrar de manera segura
                                    boolean deleted = fileStorageService.borrarArchivo(relativePath);

                                    if (deleted) {
                                        System.out.println("🗑️ Eliminado archivo antiguo: " + file.getFileName());
                                    }
                                }
                            } catch (IOException e) {
                                System.err.println("❌ Error al obtener fecha de modificación de " + file.getFileName());
                            }
                        });
            }

            System.out.println("📊 Directorio '" + subDirectory + "': " + deletedCount + " archivos procesados");

        } catch (IOException e) {
            System.err.println("❌ Error limpiando directorio '" + subDirectory + "': " + e.getMessage());
        }
    }

    /**
     * Limpia archivos específicos de un match
     */
    public void cleanupMatchFiles(Long matchId) {
        try {
            // Limpiar payments del match
            cleanupFilesByMatchId("payments", matchId);

            // Limpiar canchas del match
            cleanupFilesByMatchId("canchas", matchId);

            System.out.println("✅ Limpieza de archivos del match " + matchId + " completada");

        } catch (Exception e) {
            System.err.println("❌ Error limpiando archivos del match " + matchId + ": " + e.getMessage());
        }
    }

    /**
     * Busca y elimina archivos que contengan el matchId en el nombre
     */
    private void cleanupFilesByMatchId(String subDirectory, Long matchId) {
        try {
            Path targetDir = Paths.get(uploadsDir, subDirectory);

            if (!Files.exists(targetDir)) {
                return;
            }

            String matchPattern = "_match_" + matchId + "_";

            // Usar try-with-resources para cerrar automáticamente
            try (var files = Files.list(targetDir)) {
                files.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().contains(matchPattern))
                        .forEach(file -> {
                            // Construir la ruta relativa
                            String relativePath = subDirectory + "/" + file.getFileName().toString();

                            // Usar FileStorageService para borrar
                            boolean deleted = fileStorageService.borrarArchivo(relativePath);

                            if (deleted) {
                                System.out.println("🗑️ Eliminado archivo de match " + matchId + ": " + file.getFileName());
                            }
                        });
            }

        } catch (IOException e) {
            System.err.println("❌ Error limpiando archivos de " + subDirectory + " para match " + matchId + ": " + e.getMessage());
        }
    }
}