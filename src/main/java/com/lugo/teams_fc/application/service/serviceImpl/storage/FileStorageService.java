package com.lugo.teams_fc.application.service.serviceImpl.storage;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    @Value("${upload.dir:uploads}")
    private String baseDir;

    // Tamaño máximo por defecto (ej: 5 MB). Puedes externalizarlo si quieres.
    private static final long DEFAULT_MAX_BYTES = 5L * 1024L * 1024L;

    @PostConstruct
    public void init() {
        log.info("FileStorageService inicializado con baseDir: {}", baseDir);

        // Crear directorios base si no existen
        try {
            Files.createDirectories(Paths.get(baseDir, "payments"));
            Files.createDirectories(Paths.get(baseDir, "canchas"));
            Files.createDirectories(Paths.get(baseDir, "players"));
            log.info("Directorios creados/verificados correctamente");
        } catch (IOException e) {
            log.error("Error creando directorios: {}", e.getMessage());
        }
    }

    /**
     * Guarda un archivo multipart en la subcarpeta indicada y retorna la ruta relativa (subcarpeta/nombre).
     */
    /**
     * Guarda un archivo asociado a una liga específica.
     * Si leagueId es null, se guarda en la carpeta global (uploads/subcarpeta/).
     */
    public String guardarArchivo(MultipartFile file, Long leagueId, String subcarpeta, String nombreDeseado) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }
        if (file.getSize() > DEFAULT_MAX_BYTES) {
            throw new IllegalArgumentException("El archivo excede el tamaño máximo permitido (" + DEFAULT_MAX_BYTES + " bytes)");
        }

        String original = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String extension = original.contains(".") ? original.substring(original.lastIndexOf(".")) : ".jpg";
        String extLower = extension.toLowerCase();
        if (!extLower.matches("\\.(jpg|jpeg|png|webp|gif|pdf)")) {
            log.warn("Extensión no estándar {}, forzando .jpg", extension);
            extLower = ".jpg";
        }

        String nombreFinal = nombreDeseado + "_" + UUID.randomUUID().toString() + extLower;

        Path destinoDir;
        String rutaRelativa;
        if (leagueId == null) {
            // Archivo global: se guarda en baseDir/subcarpeta/
            destinoDir = Paths.get(baseDir, subcarpeta).toAbsolutePath().normalize();
            rutaRelativa = subcarpeta + "/" + nombreFinal;
        } else {
            // Archivo de liga: se guarda en baseDir/ligas/{leagueId}/{subcarpeta}/
            destinoDir = Paths.get(baseDir, "ligas", String.valueOf(leagueId), subcarpeta).toAbsolutePath().normalize();
            rutaRelativa = "ligas/" + leagueId + "/" + subcarpeta + "/" + nombreFinal;
        }

        Files.createDirectories(destinoDir);
        Path destinoFinal = destinoDir.resolve(nombreFinal);
        Files.copy(file.getInputStream(), destinoFinal, StandardCopyOption.REPLACE_EXISTING);
        log.info("Archivo guardado correctamente: {}", destinoFinal);

        return rutaRelativa;
    }

    /**
     * Método de compatibilidad para archivos globales (sin liga).
     * Delega en el método principal con leagueId = null.
     */
    public String guardarArchivo(MultipartFile file, String subcarpeta, String nombreDeseado) throws IOException {
        return guardarArchivo(file, null, subcarpeta, nombreDeseado);
    }
    /**
     * Borra un archivo relativo (subpath dentro de baseDir). Devuelve true si existía y se borró.
     */
    public boolean borrarArchivo(String subpath) {
        if (subpath == null || subpath.isBlank()) {
            log.debug("borrarArchivo: subpath vacío, nada que borrar");
            return false;
        }

        try {
            Path destino = Paths.get(baseDir, subpath).toAbsolutePath().normalize();

            // Verificar que el archivo existe y es regular
            if (!Files.exists(destino)) {
                log.debug("Archivo no encontrado al borrar: {}", destino);
                return false;
            }

            if (!Files.isRegularFile(destino)) {
                log.warn("No se puede borrar, no es un archivo regular: {}", destino);
                return false;
            }

            // Verificar permisos
            if (!Files.isWritable(destino)) {
                log.warn("No hay permisos de escritura para borrar: {}", destino);
                return false;
            }

            boolean deleted = Files.deleteIfExists(destino);

            if (deleted) {
                log.info("Archivo borrado: {}", destino);
            } else {
                log.warn("No se pudo borrar el archivo (deleteIfExists retornó false): {}", destino);
            }

            return deleted;

        } catch (AccessDeniedException e) {
            log.error("Acceso denegado al borrar archivo {}: {}", subpath, e.getMessage());
            return false;
        } catch (NoSuchFileException e) {
            log.debug("Archivo no encontrado al borrar {}: {}", subpath, e.getMessage());
            return false;
        } catch (DirectoryNotEmptyException e) {
            log.error("No se puede borrar, es un directorio no vacío {}: {}", subpath, e.getMessage());
            return false;
        } catch (IOException e) {
            log.error("Error IO al borrar archivo {}: {}", subpath, e.getMessage());
            return false;
        } catch (Exception e) {
            log.error("Error inesperado al borrar archivo {}: {}", subpath, e.getMessage());
            return false;
        }
    }

    /**
     * Verifica si un archivo existe
     */
    public boolean existeArchivo(String subpath) {
        if (subpath == null || subpath.isBlank()) {
            return false;
        }

        try {
            Path destino = Paths.get(baseDir, subpath).toAbsolutePath().normalize();
            return Files.exists(destino) && Files.isRegularFile(destino);
        } catch (Exception e) {
            log.error("Error verificando existencia de archivo {}: {}", subpath, e.getMessage());
            return false;
        }
    }

    /**
     * Obtiene la ruta completa de un archivo
     */
    public Path getRutaCompleta(String subpath) {
        if (subpath == null || subpath.isBlank()) {
            return null;
        }
        return Paths.get(baseDir, subpath).toAbsolutePath().normalize();
    }

    /* GETTERS/SETTERS */
    public String getBaseDir() {
        return baseDir;
    }

    public void setBaseDir(String baseDir) {
        this.baseDir = baseDir;
    }
}