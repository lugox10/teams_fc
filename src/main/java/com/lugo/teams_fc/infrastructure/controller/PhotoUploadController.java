package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerDTO;
import com.lugo.teams_fc.application.mapper.PlayerMapper;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

    private final PlayerServiceImpl playerServiceImpl;

    @Value("${upload.dir:uploads}") // 👈 ruta base desde raíz del proyecto
    private String uploadDir;

    public PhotoUploadController(PlayerServiceImpl playerServiceImpl) {
        this.playerServiceImpl = playerServiceImpl;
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
    @PostMapping(value = "/upload/players", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadPhoto(
            @RequestParam("file") @Parameter(description = "Archivo de imagen") MultipartFile file,
            @AuthenticationPrincipal @Parameter(hidden = true) UserDetails userDetails) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("❌ Archivo vacío");
        }

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String filename = System.currentTimeMillis() + "_" + originalFilename;

        try {
            // 📁 Subcarpeta específica para fotos de jugadores
            Path playersDir = Paths.get(uploadDir, "players").toAbsolutePath().normalize();
            Files.createDirectories(playersDir);

            Path filePath = playersDir.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            Optional<PlayerDTO> playerOpt = playerServiceImpl.findByUsernameIgnoreCase(userDetails.getUsername())
                    .map(PlayerMapper::toDTO);

            if (playerOpt.isPresent()) {
                PlayerDTO playerDto = playerOpt.get();
                // 🌐 URL que se usará en <img th:src="@{...}">
                playerDto.setPhoto("/uploads/players/" + filename);
                playerServiceImpl.save(playerDto);
                return ResponseEntity.ok("📸 Foto subida correctamente");
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("❌ Error al subir el archivo");
        }
    }
}
