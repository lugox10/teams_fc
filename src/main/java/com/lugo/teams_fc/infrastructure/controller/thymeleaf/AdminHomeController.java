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
@RequestMapping("/web/admin")
public class AdminHomeController {

    private final PlayerService playerService;

    public AdminHomeController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/home")
    public String homeAdmin(Model model, Principal principal) {
        String username = principal.getName();
        Optional<Player> admin = playerService.findByUsernameIgnoreCase(username);
        model.addAttribute("nombre", admin.map(Player::getUserName).orElse("Admin"));
        return "homeAdmin";//esto debuelve el html
    }
}


