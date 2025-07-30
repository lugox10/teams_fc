package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;
import jakarta.servlet.annotation.MultipartConfig;

import jakarta.validation.Valid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;

@Controller
@RequestMapping("/web/auth")
@MultipartConfig // ← si da error, usá SpringBoot: no es necesaria
public class RegistroWebController {


    private final PlayerServiceImpl playerServiceImpl;

    public RegistroWebController(PlayerServiceImpl playerServiceImpl) {
        this.playerServiceImpl = playerServiceImpl;
    }

    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model) {
        PlayerDTO player = new PlayerDTO();
        player.setPersonalData(new PersonalDataDTO());
        model.addAttribute("player", player);
        model.addAttribute("positions", PlayingPosition.values());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("player") PlayerDTO dto,
            BindingResult result,
            @RequestParam("file") MultipartFile file, // 👈 importante: recibe el archivo
            Model model) {

        if (result.hasErrors()) {
            model.addAttribute("positions", PlayingPosition.values());
            return "auth/registro";
        }

        // Verifica si el username ya existe
        if (playerServiceImpl.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            model.addAttribute("error", "El nombre de usuario ya está en uso");
            model.addAttribute("positions", PlayingPosition.values());
            return "auth/registro";
        }

        // 👇 Aquí va tu bloque para guardar la imagen en disco
        if (file != null && !file.isEmpty()) {
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path uploadPath = Paths.get("src/main/resources/static/images/uploads/players/");

            try {
                Files.createDirectories(uploadPath); // asegura que exista el directorio
                Path filePath = uploadPath.resolve(fileName);
                Files.write(filePath, file.getBytes());

                // Guarda la ruta relativa en el DTO
                dto.setPhoto("/images/uploads/players/" + fileName);

            } catch (IOException e) {
                e.printStackTrace(); // podés loggear o mostrar error elegante si querés
            }
        }

        // Codifica la contraseña y setea los datos
        String encodedPassword = new BCryptPasswordEncoder()
                .encode(dto.getPersonalData().getPassword());
        dto.getPersonalData().setPassword(encodedPassword);

        dto.setRegistrationDate(LocalDateTime.now());
        dto.setRole(RoleType.USER);

        // Guarda el jugador
        playerServiceImpl.save(dto);

        return "redirect:/web/login";
    }


}