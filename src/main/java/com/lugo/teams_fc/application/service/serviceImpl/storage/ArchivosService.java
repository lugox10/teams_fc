package com.lugo.teams_fc.application.service.serviceImpl.storage;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ArchivosService {

    private final FileStorageService fileStorageService;
    private final FileCleanupService fileCleanupService;

    public ArchivosService(FileStorageService fileStorageService, FileCleanupService fileCleanupService) {
        this.fileStorageService = fileStorageService;
        this.fileCleanupService = fileCleanupService;
    }

    /**
     * Método coordinado para subir un archivo
     */
    public String subirArchivo(MultipartFile file, String subcarpeta, String nombreDeseado) throws Exception {
        return fileStorageService.guardarArchivo(file, subcarpeta, nombreDeseado);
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