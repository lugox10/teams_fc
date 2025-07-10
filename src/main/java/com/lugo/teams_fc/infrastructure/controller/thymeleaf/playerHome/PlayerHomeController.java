package com.lugo.teams_fc.infrastructure.controller.thymeleaf.playerHome;

import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/player")
public class PlayerHomeController {

    @GetMapping("/home")
    public String homePlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("username", user.getUsername());
        model.addAttribute("rol", "JUGADOR");
        return "user/homePlayer";
    }
}