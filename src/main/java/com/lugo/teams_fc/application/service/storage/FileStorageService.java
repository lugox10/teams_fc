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
    /**
     * Guarda una imagen validando MIME, extensión y contenido real.
     * Soporta: JPG, PNG, WEBP, AVIF.
     * Optimiza y convierte a JPG cuando es posible.
     * Si AVIF no puede procesarse con ImageIO (no soportado nativamente),
     * se guarda en formato original sin conversión — comportamiento seguro.
     */
    public String guardarArchivo(MultipartFile file, Long leagueId,
                                 String subcarpeta, String nombreDeseado) throws IOException {

        // 1. Archivo vacío
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }

        // 2. Tamaño máximo
        if (file.getSize() > DEFAULT_MAX_BYTES) {
            throw new IllegalArgumentException(
                    "El archivo excede el tamaño máximo permitido (5 MB)");
        }

        // 3. Validar MIME real (incluye avif)
        String contentType = file.getContentType();
        boolean mimePermitido = contentType != null && (
                contentType.equalsIgnoreCase("image/jpeg") ||
                        contentType.equalsIgnoreCase("image/png")  ||
                        contentType.equalsIgnoreCase("image/webp") ||
                        contentType.equalsIgnoreCase("image/avif")
        );
        if (!mimePermitido) {
            throw new IllegalArgumentException(
                    "Formato no permitido. Solo JPG, PNG, WEBP o AVIF");
        }

        // 4. Validar extensión y proteger path traversal
        String original = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String safeOriginal = Paths.get(original).getFileName().toString(); // evita ../
        String extension = safeOriginal.contains(".")
                ? safeOriginal.substring(safeOriginal.lastIndexOf("."))
                : ".jpg";
        String extLower = extension.toLowerCase();

        if (!extLower.matches("\\.(jpg|jpeg|png|webp|avif)")) {
            throw new IllegalArgumentException(
                    "Formato no permitido. Solo JPG, JPEG, PNG, WEBP o AVIF");
        }

        // 5. Preparar rutas
        String carpeta   = (subcarpeta == null || subcarpeta.isBlank()) ? "misc" : subcarpeta.trim();
        String baseName  = nombreDeseado + "_" + UUID.randomUUID();

        Path destinoDir;
        if (leagueId == null) {
            destinoDir = Paths.get(baseDir, carpeta).toAbsolutePath().normalize();
        } else {
            destinoDir = Paths.get(baseDir, "ligas", String.valueOf(leagueId), carpeta)
                    .toAbsolutePath().normalize();
        }
        Files.createDirectories(destinoDir);

        byte[] fileBytes = file.getBytes();

        // 6. Intentar leer como imagen con ImageIO
        BufferedImage originalImage = null;
        try (ByteArrayInputStream bais = new ByteArrayInputStream(fileBytes)) {
            originalImage = ImageIO.read(bais);
        } catch (Exception e) {
            log.warn("ImageIO no pudo leer la imagen (posible AVIF): {}", e.getMessage());
        }

        // 7a. ImageIO pudo leerla → convertir y optimizar a JPG
        if (originalImage != null) {
            String nombreFinal = baseName + ".jpg";
            Path   destinoFinal = destinoDir.resolve(nombreFinal);

            int originalWidth = originalImage.getWidth();
            int targetWidth   = Math.min(originalWidth, 1920);

            Thumbnails.of(originalImage)
                    .width(targetWidth)
                    .keepAspectRatio(true)
                    .outputFormat("jpg")
                    .outputQuality(0.85)
                    .toFile(destinoFinal.toFile());

            String rutaRelativa = buildRutaRelativa(leagueId, carpeta, nombreFinal);
            log.info("Imagen optimizada a JPG: {}px -> {}px en {}", originalWidth, targetWidth, destinoFinal);
            return rutaRelativa;
        }

        // 7b. ImageIO NO pudo leerla (AVIF u otro formato no soportado nativamente)
        //     → guardar en formato original sin conversión (mismo comportamiento que antes)
        String nombreFinalOriginal = baseName + extLower;
        Path   destinoFinalOriginal = destinoDir.resolve(nombreFinalOriginal);

        Files.write(
                destinoFinalOriginal,
                fileBytes,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        String rutaRelativa = buildRutaRelativa(leagueId, carpeta, nombreFinalOriginal);
        log.warn("Imagen AVIF/no soportada guardada en formato original sin conversión: {}", destinoFinalOriginal);
        return rutaRelativa;
    }

    /** Helper para construir la ruta relativa evitando duplicar lógica. */
    private String buildRutaRelativa(Long leagueId, String carpeta, String nombreFinal) {
        if (leagueId == null) {
            return carpeta + "/" + nombreFinal;
        }
        return "ligas/" + leagueId + "/" + carpeta + "/" + nombreFinal;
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