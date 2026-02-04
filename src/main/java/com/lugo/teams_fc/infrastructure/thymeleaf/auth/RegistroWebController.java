package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/web/auth")
public class RegistroWebController {

    private final PlayerService     playerService;
    private final FileStorageService storage;

    public RegistroWebController(PlayerService playerService,
                                 FileStorageService storage) {
        this.playerService = playerService;
        this.storage       = storage;
    }

    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model) {
        PlayerDTO dto = new PlayerDTO();
        dto.setPersonalData(new PersonalDataDTO());
        model.addAttribute("player",    dto);
        model.addAttribute("positions", PlayingPosition.values());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("player") PlayerDTO dto,
            BindingResult result,
            @RequestParam("file") MultipartFile file,
            Model model
    ) throws IOException {
        if (result.hasErrors()) {
            model.addAttribute("positions", PlayingPosition.values());
            return "auth/registro";
        }

        // 1) Verificar duplicado de username
        if (playerService.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            model.addAttribute("error",     "El nombre de usuario ya está en uso");
            model.addAttribute("positions", PlayingPosition.values());
            return "auth/registro";
        }

        // 2) Guardar foto (si existe)
        if (file != null && !file.isEmpty()) {
            // → Devuelve algo como "players/pepe_foto.jpg"
            String ruta = storage.guardarArchivo(
                    file,
                    "players",
                    dto.getUserName() + "_foto"
            );
            // Thymeleaf la consumirá como /uploads/players/pepe_foto.jpg
            dto.setPhoto("/uploads/" + ruta);
        }

        // 3) Codificar contraseña y demás campos
        String encoded = new BCryptPasswordEncoder()
                .encode(dto.getPersonalData().getPassword());
        dto.getPersonalData().setPassword(encoded);
        dto.setRegistrationDate(LocalDateTime.now());
        dto.setRole(RoleType.USER);

        // 4) Guardar al jugador
        playerService.save(dto);

        return "redirect:/web/login";
    }

    @GetMapping("/reglas")
    public String verReglas() {
        return "docs/reglas"; // Thymeleaf busca templates/docs/reglas.html
    }

}
