package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.domain.model.Player;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.Optional;

@Controller
@RequestMapping("/web/player")
public class UserHomeController {

    private final PlayerService playerService;

    public UserHomeController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/home")
    public String homeUser(Model model, Principal principal) {
        System.out.println("👉 Entrando a /web/user/home con usuario: " + principal.getName());
        String username = principal.getName();
        Optional<Player> user = playerService.findByUsernameIgnoreCase(username);
        model.addAttribute("nombre", user.map(Player::getUserName).orElse("Usuario"));
        model.addAttribute("rol", user.map(p -> p.getRole().name()).orElse("SIN ROL"));
        return "homePlayer";
    }
}
