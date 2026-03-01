package com.lugo.teams_fc.application.service.serviceImpl.storage;

import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ArchivosService {

    private final FileStorageService fileStorageService;
    private final FileCleanupService fileCleanupService;
    private final ActiveLeagueService activeLeagueService;

    public ArchivosService(FileStorageService fileStorageService, FileCleanupService fileCleanupService, ActiveLeagueService activeLeagueService) {
        this.fileStorageService = fileStorageService;
        this.fileCleanupService = fileCleanupService;
        this.activeLeagueService = activeLeagueService;
    }

    /**
     * Método coordinado para subir un archivo (ahora usa el leagueId de la liga activa)
     */
    public String subirArchivo(MultipartFile file, String subcarpeta, String nombreDeseado) throws Exception {
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        return fileStorageService.guardarArchivo(file, leagueId, subcarpeta, nombreDeseado);
    }

    /**
     * Método coordinado para borrar archivos de un match
     */
    public void limpiarArchivosMatch(Long matchId) {
        fileCleanupService.cleanupMatchFiles(matchId);
    }

    /**
     * Verifica si un archivo existe
     */
    public boolean existeArchivo(String rutaRelativa) {
        return fileStorageService.existeArchivo(rutaRelativa);
    }

    /**
     * Obtiene la ruta completa para servir archivos
     */
    public String getRutaParaWeb(String rutaRelativa) {
        // Esto es útil para construir URLs en los controladores
        return "/uploads/" + rutaRelativa;
    }
}