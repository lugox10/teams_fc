package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.RegistroYCrearAdminLigaDTO;
import com.lugo.teams_fc.application.service.services.PlayerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/web/league")  // Misma base que el otro controlador
@RequiredArgsConstructor
public class RegistroLeagueWebController {

    private final PlayerService playerService;

    // IMPORTANTE: Usamos "/registro-league" para no chocar con el de jugadores
    @GetMapping("/registro-league")
    public String mostrarFormularioRegistroAdmin(Model model) {
        model.addAttribute("registroDTO", new RegistroYCrearAdminLigaDTO());
        return "leagues/registro-ligas";
    }

    @PostMapping("/registro-league")
    public String procesarRegistroAdmin(
            @Valid @ModelAttribute("registroDTO") RegistroYCrearAdminLigaDTO dto,
            BindingResult result,
            @RequestParam(value = "fotoUsuario", required = false) MultipartFile fotoUsuario,
            @RequestParam(value = "logoLiga", required = false) MultipartFile logoLiga,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (result.hasErrors()) {
            return "leagues/registro-ligas";
        }
        dto.setLogoLiga(logoLiga);

        try {
            playerService.registrarAdminConLiga(dto);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ ¡Registro exitoso! Ya puedes iniciar sesión.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/home";

        } catch (IOException e) {
            model.addAttribute("alertMessage", "❌ Error al subir el logo. Verifica el archivo e intenta de nuevo.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";

        } catch (org.springframework.web.server.ResponseStatusException e) {
            // e.getReason() viene de tus propios mensajes en el service → son seguros y amigables
            model.addAttribute("alertMessage", "❌ " + e.getReason());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";

        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
            String friendly;
            if (msg.contains("leagues") && msg.contains("name")) {
                friendly = "Ya existe una liga con ese nombre. Elige otro.";
            } else if (msg.contains("username") || msg.contains("user_name")) {
                friendly = "El nombre de usuario ya está en uso. Elige otro.";
            } else if (msg.contains("email")) {
                friendly = "El correo electrónico ya está registrado por otra cuenta.";
            } else {
                friendly = "Algunos datos ya están en uso. Revisa el nombre de usuario, correo o liga e intenta de nuevo.";
            }
            model.addAttribute("alertMessage", "❌ " + friendly);
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";

        } catch (Exception e) {
            model.addAttribute("alertMessage", "❌ No se pudo completar el registro. Intenta nuevamente en unos segundos.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";
        }
    }
}