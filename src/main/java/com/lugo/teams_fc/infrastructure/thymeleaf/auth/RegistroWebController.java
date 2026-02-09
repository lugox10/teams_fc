package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/web/auth")
public class RegistroWebController {

    private final PlayerService playerService;
    private final FileStorageService storage;

    public RegistroWebController(PlayerService playerService,
                                 FileStorageService storage) {
        this.playerService = playerService;
        this.storage = storage;
    }

    // FORM
    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model) {
        PlayerDTO player = new PlayerDTO();
        player.setPersonalData(new PersonalDataDTO()); // evita NPE en thymeleaf
        model.addAttribute("player", player);
        model.addAttribute("positions", PlayingPosition.values());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("player") PlayerDTO dto,
            BindingResult result,
            @RequestParam(value = "file", required = false) MultipartFile file,
            Model model,
            RedirectAttributes redirectAttributes
    ) throws IOException {

        // 1) Validación de formulario
        if (result.hasErrors()) {
            model.addAttribute("player", dto);
            model.addAttribute("positions", PlayingPosition.values());
            return "auth/registro"; // Sin toast para errores de validación
        }

        // 2) Validación username - ERROR EN CAMPO
        if (playerService.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            model.addAttribute("player", dto);
            model.addAttribute("positions", PlayingPosition.values());
            model.addAttribute("fieldErrorUsername", "✋ Este nombre de usuario ya está registrado.");
            return "auth/registro";
        }

        // 3) Validación email - ERROR EN CAMPO
        if (playerService.existsByEmail(dto.getPersonalData().getEmail())) {
            model.addAttribute("player", dto);
            model.addAttribute("positions", PlayingPosition.values());
            model.addAttribute("fieldErrorEmail", "  Este email ya está en uso.");
            return "auth/registro";
        }

        // 4) Procesar registro
        try {
            // Foto opcional
            if (file != null && !file.isEmpty()) {
                String ruta = storage.guardarArchivo(file, "players", dto.getUserName() + "_foto");
                dto.setPhoto("/uploads/" + ruta);
            }

            dto.setRegistrationDate(LocalDateTime.now());
            playerService.save(dto);

            // ✅ ÉXITO - TOAST VISIBLE
            redirectAttributes.addFlashAttribute("alertMessage",
                    "🎉 ¡Registro exitoso! Ya puedes iniciar sesión.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);

        } catch (Exception e) {
            // ❌ ERROR SERVER - TOAST VISIBLE
            model.addAttribute("player", dto);
            model.addAttribute("positions", PlayingPosition.values());
            model.addAttribute("alertMessage",
                    "⚠️ Error en el servidor. Por favor, intenta nuevamente.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        return "redirect:/web/login";
    }

    @GetMapping("/reglas")
    public String verReglas() {
        return "docs/reglas";
    }
}
