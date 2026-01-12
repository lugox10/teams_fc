package com.lugo.teams_fc.application.service.serviceImpl.storage;

import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class QrStorageService {

    private static final Logger log = LoggerFactory.getLogger(QrStorageService.class);
    private final MatchRepository matchRepository;
    private final FileStorageService fileStorageService;

    private static final String QR_SUB_DIR = "qr";

    public QrStorageService(MatchRepository matchRepository, FileStorageService fileStorageService) {
        this.matchRepository = matchRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Sube un nuevo QR para un match, borrando el anterior si existe
     */
    public String uploadQrForMatch(Long matchId, MultipartFile file) throws IOException {
        Optional<Match> matchOpt = matchRepository.findById(matchId);
        if (matchOpt.isEmpty()) {
            throw new IllegalArgumentException("Match no encontrado: " + matchId);
        }

        Match match = matchOpt.get();

        // Borrar QR anterior si existe
        deleteOldQr(match);

        // Generar nombre único para el nuevo QR
        String qrName = generateQrName(matchId);

        // Guardar el nuevo QR
        String qrPath = fileStorageService.guardarArchivo(file, QR_SUB_DIR, qrName);

        // Actualizar el match con la nueva ruta
        match.setQrPath(qrPath);
        match.setQrUpdatedAt(LocalDateTime.now());
        matchRepository.save(match);

        log.info("QR actualizado para match {}: {}", matchId, qrPath);
        return qrPath;
    }

    /**
     * Borra el QR anterior de un match
     */
    private void deleteOldQr(Match match) {
        if (match.getQrPath() != null && !match.getQrPath().isEmpty()) {
            try {
                boolean deleted = fileStorageService.borrarArchivo(match.getQrPath());
                if (deleted) {
                    log.info("QR anterior borrado para match {}: {}", match.getId(), match.getQrPath());
                }
            } catch (Exception e) {
                log.warn("No se pudo borrar el QR anterior del match {}: {}", match.getId(), e.getMessage());
            }
        }
    }

    /**
     * Genera un nombre único para el QR
     */
    private String generateQrName(Long matchId) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        return "qr_match_" + matchId + "_" + timestamp + "_" + uuid;
    }

    /**
     * Obtiene la ruta del QR de un match
     */
    public String getQrPathForMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .map(Match::getQrPath)
                .orElse(null);
    }

    /**
     * Borra todos los QR antiguos (ejecutar periódicamente)
     */
    public void cleanupOldQrFiles(int daysToKeep) {
        try {
            Path qrDir = Paths.get(fileStorageService.getBaseDir(), QR_SUB_DIR);

            if (!Files.exists(qrDir)) {
                return;
            }

            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysToKeep);

            Files.list(qrDir)
                    .filter(Files::isRegularFile)
                    .forEach(file -> {
                        try {
                            LocalDateTime lastModified = Files.getLastModifiedTime(file).toInstant()
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toLocalDateTime();

                            if (lastModified.isBefore(cutoffDate)) {
                                String relativePath = QR_SUB_DIR + "/" + file.getFileName().toString();
                                boolean deleted = fileStorageService.borrarArchivo(relativePath);
                                if (deleted) {
                                    log.info("QR antiguo borrado: {}", file.getFileName());
                                }
                            }
                        } catch (Exception e) {
                            log.error("Error procesando archivo QR: {}", file.getFileName(), e);
                        }
                    });

        } catch (Exception e) {
            log.error("Error limpiando QR antiguos: {}", e.getMessage());
        }
    }

    /**
     * Borra el QR de un match específico
     */
    public boolean deleteMatchQr(Long matchId) {
        Optional<Match> matchOpt = matchRepository.findById(matchId);
        if (matchOpt.isEmpty()) {
            return false;
        }

        Match match = matchOpt.get();
        boolean deleted = false;

        if (match.getQrPath() != null && !match.getQrPath().isEmpty()) {
            deleted = fileStorageService.borrarArchivo(match.getQrPath());
            if (deleted) {
                match.setQrPath(null);
                match.setQrUpdatedAt(null);
                matchRepository.save(match);
                log.info("QR borrado para match {}", matchId);
            }
        }

        return deleted;
    }
}