package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/public")
public class EncuentroPublicoController {

    private final MatchService matchService;

    public EncuentroPublicoController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/encuentro-actual")
    public String verEncuentroActual(Model model) {
        SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
        model.addAttribute("encuentro", encuentro);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            model.addAttribute("username", auth.getName());
            model.addAttribute("isAdmin", auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        } else {
            model.addAttribute("username", null);
            model.addAttribute("isAdmin", false);
        }

        return "web/encuentro-actual";
    }
}

