package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PlayerDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PersonalDataDTO;
import com.lugo.teams_fc.application.service.services.PlayerService;
import com.lugo.teams_fc.application.service.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model,
                                            @RequestParam(required = false) Long ligaId) {
        PlayerDTO player = new PlayerDTO();
        player.setPersonalData(new PersonalDataDTO());
        model.addAttribute("player", player);
        model.addAttribute("positions", PlayingPosition.values());
        model.addAttribute("ligaId", ligaId);
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("player") PlayerDTO dto,
            BindingResult result,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(required = false) Long ligaId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        dto.setUserName(dto.getUserName() != null ? dto.getUserName().trim() : null);
        dto.setName(dto.getName() != null ? dto.getName().trim() : null);
        if (dto.getLastName() != null) {
            dto.setLastName(dto.getLastName().trim());
        }

        // 1. Recuperar ligaId de sesión si no viene en request
        if (ligaId == null) {
            ligaId = (Long) session.getAttribute("ligaId");
            System.out.println("⚽ LIGA ID RECUPERADO DE SESIÓN: " + ligaId);
        } else {
            // Guardar en sesión por si acaso
            session.setAttribute("ligaId", ligaId);
            System.out.println("⚽ LIGA ID RECIBIDO Y GUARDADO EN SESIÓN: " + ligaId);
        }

        model.addAttribute("positions", PlayingPosition.values());

        // 2. Validaciones
        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "❌ Por favor, corrige los errores en el formulario");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        if (playerService.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            model.addAttribute("fieldErrorUsername", "✋ Este nombre de usuario ya está registrado.");
            model.addAttribute("alertMessage", "❌ Este nombre de usuario ya está registrado");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        if (playerService.existsByEmail(dto.getPersonalData().getEmail())) {
            model.addAttribute("fieldErrorEmail", "✉️ Este email ya está en uso.");
            model.addAttribute("alertMessage", "❌ Este email ya está registrado");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        // 3. Guardar jugador
        try {
            // Foto
            if (file != null && !file.isEmpty()) {
                String ruta = storage.guardarArchivo(file, "players", dto.getUserName() + "_foto");
                dto.setPhoto("/uploads/" + ruta);
            }

            dto.setRegistrationDate(LocalDateTime.now());
            PlayerDTO jugadorGuardado = playerService.save(dto);
            System.out.println("✅ Jugador guardado con ID: " + jugadorGuardado.getId());

            // 4. Asociar a la liga si hay ligaId
            if (ligaId != null) {
                playerService.asociarJugadorALiga(jugadorGuardado.getId(), ligaId);
                System.out.println("✅ Jugador asociado a liga " + ligaId);
                session.removeAttribute("ligaId"); // opcional
            } else {
                System.out.println("⚠️ No hay ligaId, el jugador no se asoció a ninguna liga");
            }

            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ ¡Registro exitoso! Ya puedes iniciar sesión.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);

            return "redirect:/";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage",
                    "❌ Error: " + e.getMessage() + ". Intenta nuevamente.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

    }

    @GetMapping("/reglas")
    public String verReglas() {
        return "docs/reglas";
    }
}