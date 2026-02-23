package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.SeeCurrentMeetingDTO;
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

    @GetMapping("/web/home")
    public String home(Model model) {
        try {
            SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
            String fotoCanchapath = (encuentro.getFotoCancha() != null)
                    ? "/uploads/" + encuentro.getFotoCancha()
                    : null;
            model.addAttribute("encuentro", encuentro);
            model.addAttribute("fotoCanchapath", fotoCanchapath);
        } catch (Exception e) {
            model.addAttribute("encuentro", null);
            model.addAttribute("fotoCanchapath", null);
        }
        return "auth/home";
    }
}
