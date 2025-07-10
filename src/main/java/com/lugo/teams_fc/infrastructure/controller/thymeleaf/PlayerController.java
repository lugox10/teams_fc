package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@Controller
@RequestMapping ("/web/player")
public class PlayerController {


    @GetMapping("/perfil")
    public String verPerfil(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("player", user.getPlayer());
        return "player/perfil";
    }
}