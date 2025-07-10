package com.lugo.teams_fc.infrastructure.controller.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/")
public class HomePublicoController {

    private final MatchService matchService;

    public HomePublicoController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public String home(Model model) {
        try {
            SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
            model.addAttribute("encuentro", encuentro);
        } catch (ResponseStatusException e) {
            model.addAttribute("encuentro", null);
        }
        return "auth/home";
    }

}
