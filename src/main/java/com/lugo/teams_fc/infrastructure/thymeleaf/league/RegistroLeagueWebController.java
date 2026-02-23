package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.RegistroYCrearAdminLigaDTO;
import com.lugo.teams_fc.application.service.PlayerService;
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
            return "leagues/registro-ligas";  // Ajuste según punto 3
        }


        dto.setLogoLiga(logoLiga);

        try {
            playerService.registrarAdminConLiga(dto);
            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ ¡Registro exitoso! Ya puedes iniciar sesión.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/home";
        } catch (IOException e) {
            model.addAttribute("alertMessage", "❌ Error al subir archivos: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";
        } catch (Exception e) {
            model.addAttribute("alertMessage", "❌ Error en el registro: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            return "leagues/registro-ligas";
        }
    }
}