package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.PlayerRegistroDTO;
import com.lugo.teams_fc.application.service.services.PlayerService;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/web/auth")
public class RegistroWebController {

    private final PlayerService playerService;
    private final AuthenticationManager authenticationManager;

    public RegistroWebController(PlayerService playerService,
                                 AuthenticationManager authenticationManager) {
        this.playerService = playerService;
        this.authenticationManager = authenticationManager;
    }

    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model,
                                            @RequestParam(required = false) Long ligaId) {
        model.addAttribute("player", new PlayerRegistroDTO());
        model.addAttribute("positions", PlayingPosition.values());
        model.addAttribute("ligaId", ligaId);
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("player") PlayerRegistroDTO dto,
            BindingResult result,
            @RequestParam(value = "foto", required = false) MultipartFile foto,
            @RequestParam(required = false) Long ligaId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Normalizar campos
        dto.setUserName(dto.getUserName() != null ? dto.getUserName().trim() : null);
        dto.setName(dto.getName() != null ? dto.getName().trim() : null);
        if (dto.getLastName() != null) dto.setLastName(dto.getLastName().trim());
        dto.setFoto(foto);

        // ========== NUEVA NORMALIZACIÓN ADICIONAL ==========
        // Normalizar userName: trim y a mayúsculas
        if (dto.getUserName() != null) {
            dto.setUserName(dto.getUserName().trim().toUpperCase());
        }
        // Normalizar nombre y apellido: trim y eliminar espacios dobles
        if (dto.getName() != null) {
            dto.setName(dto.getName().trim().replaceAll("\\s+", " "));
        }
        if (dto.getLastName() != null) {
            dto.setLastName(dto.getLastName().trim().replaceAll("\\s+", " "));
        }
        // Email en minúsculas
        if (dto.getEmail() != null) {
            dto.setEmail(dto.getEmail().trim().toLowerCase());
        }

        // Recuperar ligaId de sesión si no viene
        if (ligaId == null) {
            ligaId = (Long) session.getAttribute("ligaId");
        } else {
            session.setAttribute("ligaId", ligaId);
        }

        model.addAttribute("positions", PlayingPosition.values());

        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "❌ Por favor, corrige los errores en el formulario");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        if (playerService.existsByUsername(dto.getUserName())) {
            model.addAttribute("fieldErrorUsername", "✋ Este nombre de usuario ya está registrado.");
            model.addAttribute("alertMessage", "❌ Este nombre de usuario ya está registrado");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        if (playerService.existsByEmail(dto.getEmail())) {
            model.addAttribute("fieldErrorEmail", "✉️ Este email ya está en uso.");
            model.addAttribute("alertMessage", "❌ Este email ya está registrado");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "auth/registro";
        }

        try {
            playerService.registrarJugador(dto, ligaId);
            if (ligaId != null) session.removeAttribute("ligaId");

            // 🔐 Autenticar automáticamente al usuario después del registro
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(dto.getUserName(), dto.getPassword());
            Authentication authentication = authenticationManager.authenticate(authToken);
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 🏠 Redirigir al home del jugador
            return "redirect:/web/player/home";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage", "❌ Error: " + e.getMessage() + ". Intenta nuevamente.");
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