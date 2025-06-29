package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerService;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;

@Tag(name = "Fotos de Perfil", description = "Subida y gestión de fotos de jugadores")
@RestController
@RequestMapping("/photos")
public class PhotoUploadController {

    private final PlayerService playerService;

    @Value("${upload.dir:src/main/resources/static/uploads}")
    private String uploadDir;

    public PhotoUploadController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @Operation(
            summary = "Subir foto de perfil",
            description = "Permite a un jugador autenticado subir una foto que se guardará como su avatar",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Foto subida correctamente"),
                    @ApiResponse(responseCode = "400", description = "Archivo vacío o inválido"),
                    @ApiResponse(responseCode = "404", description = "Jugador no encontrado"),
                    @ApiResponse(responseCode = "500", description = "Error del servidor al guardar la imagen")
            }
    )
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadPhoto(
            @RequestParam("file") @Parameter (description = "Archivo de imagen") MultipartFile file,
            @AuthenticationPrincipal @Parameter(hidden = true) UserDetails userDetails) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Archivo vacío");
        }

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String filename = System.currentTimeMillis() + "_" + originalFilename;

        try {
            Path path = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(path);
            Path filePath = path.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            Optional<PlayerDTO> playerOpt = playerService.findByUsernameIgnoreCase(userDetails.getUsername())
                    .map(PlayerMapper::toDTO);

            if (playerOpt.isPresent()) {
                PlayerDTO playerDto = playerOpt.get();
                playerDto.setPhoto("/uploads/" + filename);
                playerService.save(playerDto);
                return ResponseEntity.ok("📸 Foto subida correctamente");
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("❌ Error al subir el archivo");
        }
    }
}
