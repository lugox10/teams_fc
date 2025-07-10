/*package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/player")
public class PlayerProfileController {

    private final PlayerService playerService;


    public PlayerProfileController (PlayerService playerService) {
        this.playerService = playerService;

    }

    @GetMapping ("/perfil")
    public String verPerfil (@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        PlayerDTO player = playerService.findByUsername (user.getUsername ()).orElseThrow (() -> new RuntimeException ("Jugador no encontrado"));

        model.addAttribute ("player", player);
        model.addAttribute ("stats", statsService.getPlayerStats (user.getUsername ()));

        return "player/perfil";
    }

    @GetMapping ("/perfil/editar")
    public String mostrarFormularioEdicion (@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        // Implementación para edición de perfil
    }

    @PostMapping ("/perfil/editar")
    public String actualizarPerfil (@Valid @ModelAttribute PlayerUpdateDTO dto, BindingResult result, @AuthenticationPrincipal UserDetailsImpl user) {
        // Implementación para guardar cambios
    }
}*/