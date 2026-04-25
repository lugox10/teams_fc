package com.lugo.teams_fc.application.service.storage;

import jakarta.annotation.PostConstruct;
import net.coobird.thumbnailator.Thumbnails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    @Value("${upload.dir:uploads}")
    private String baseDir;

    private static final long DEFAULT_MAX_BYTES = 5L * 1024L * 1024L;

    @PostConstruct
    public void init() {
        log.info("FileStorageService inicializado con baseDir: {}", baseDir);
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
     * Guarda un archivo (solo imágenes JPG/PNG/WEBP, sin PDF ni GIF).
     * Se redimensiona a 1920px de ancho máximo y se convierte a JPG con calidad 85%.
     */
    public String guardarArchivo(MultipartFile file, Long leagueId, String subcarpeta, String nombreDeseado) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }

        if (file.getSize() > DEFAULT_MAX_BYTES) {
            throw new IllegalArgumentException("El archivo excede el tamaño máximo permitido (" + DEFAULT_MAX_BYTES + " bytes)");
        }

        // Validar extensión permitida
        String original = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String extension = original.contains(".") ? original.substring(original.lastIndexOf(".")) : ".jpg";
        String extLower = extension.toLowerCase();

        if (!extLower.matches("\\.(jpg|jpeg|png|webp|avif)")) {
            throw new IllegalArgumentException("Formato no permitido. Solo JPG, JPEG, PNG, WEBP o AVIF");
        }

        // Normalizar subcarpeta
        String carpeta = (subcarpeta == null || subcarpeta.isBlank()) ? "misc" : subcarpeta.trim();

        // Base del nombre
        String baseName = nombreDeseado + "_" + UUID.randomUUID();

        // Rutas
        Path destinoDir;
        String rutaRelativa;

        if (leagueId == null) {
            destinoDir = Paths.get(baseDir, carpeta).toAbsolutePath().normalize();
        } else {
            destinoDir = Paths.get(baseDir, "ligas", String.valueOf(leagueId), carpeta).toAbsolutePath().normalize();
        }

        Files.createDirectories(destinoDir);

        byte[] fileBytes = file.getBytes();

        // Intentar convertir/optimizar a JPG si ImageIO lo soporta
        try (ByteArrayInputStream bais = new ByteArrayInputStream(fileBytes)) {
            BufferedImage originalImage = ImageIO.read(bais);

            if (originalImage != null) {
                String nombreFinal = baseName + ".jpg";
                Path destinoFinal = destinoDir.resolve(nombreFinal);

                int originalWidth = originalImage.getWidth();
                int originalHeight = originalImage.getHeight();
                int targetWidth = Math.min(originalWidth, 1920);

                Thumbnails.of(originalImage)
                        .width(targetWidth)
                        .keepAspectRatio(true)
                        .outputFormat("jpg")
                        .outputQuality(0.85)
                        .toFile(destinoFinal.toFile());

                if (leagueId == null) {
                    rutaRelativa = carpeta + "/" + nombreFinal;
                } else {
                    rutaRelativa = "ligas/" + leagueId + "/" + carpeta + "/" + nombreFinal;
                }

                log.info("Imagen optimizada y convertida a JPG: {}x{} -> width={} guardada en {}",
                        originalWidth, originalHeight, targetWidth, destinoFinal);

                return rutaRelativa;
            }
        } catch (Exception e) {
            log.warn("No se pudo convertir la imagen a JPG, se guardará en formato original: {}", e.getMessage());
        }

        // Fallback robusto: guardar el archivo original con su extensión real
        String nombreFinalOriginal = baseName + extLower;
        Path destinoFinalOriginal = destinoDir.resolve(nombreFinalOriginal);

        Files.write(
                destinoFinalOriginal,
                fileBytes,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        if (leagueId == null) {
            rutaRelativa = carpeta + "/" + nombreFinalOriginal;
        } else {
            rutaRelativa = "ligas/" + leagueId + "/" + carpeta + "/" + nombreFinalOriginal;
        }

        log.info("Archivo guardado en formato original sin conversión: {}", destinoFinalOriginal);
        return rutaRelativa;
    }
    /**
     * Método de compatibilidad para archivos globales (sin liga).
     */
    public String guardarArchivo(MultipartFile file, String subcarpeta, String nombreDeseado) throws IOException {
        return guardarArchivo(file, null, subcarpeta, nombreDeseado);
    }

    // ========== MÉTODOS DE BORRADO, EXISTENCIA Y RUTAS (SIN CAMBIOS, IGUAL QUE ORIGINAL) ==========
    public boolean borrarArchivo(String subpath) {
        if (subpath == null || subpath.isBlank()) {
            log.debug("borrarArchivo: subpath vacío, nada que borrar");
            return false;
        }
        try {
            Path destino = Paths.get(baseDir, subpath).toAbsolutePath().normalize();
            if (!Files.exists(destino)) {
                log.debug("Archivo no encontrado al borrar: {}", destino);
                return false;
            }
            if (!Files.isRegularFile(destino)) {
                log.warn("No se puede borrar, no es un archivo regular: {}", destino);
                return false;
            }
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

    public Path getRutaCompleta(String subpath) {
        if (subpath == null || subpath.isBlank()) {
            return null;
        }
        return Paths.get(baseDir, subpath).toAbsolutePath().normalize();
    }

    public String getBaseDir() {
        return baseDir;
    }

    public void setBaseDir(String baseDir) {
        this.baseDir = baseDir;
    }
}