package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/")
public class HomePublicoController {

    private final MatchService matchService;

    public HomePublicoController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping("/")
    public String home(Model model) {
        SeeCurrentMeetingDTO encuentro;

        try {
            encuentro = matchService.verEncuentroActual();
            if (encuentro == null) {
                encuentro = new SeeCurrentMeetingDTO();
                encuentro.setSinEncuentro(true);
            }
        } catch (Exception ex) {
            encuentro = new SeeCurrentMeetingDTO();
            encuentro.setSinEncuentro(true);
        }

        // 📸 Lógica de la foto
        String fotoCanchapath;
        if (!encuentro.isSinEncuentro() && encuentro.getFotoCancha() != null && !encuentro.getFotoCancha().isEmpty()) {
            fotoCanchapath = "/uploads/" + encuentro.getFotoCancha();
        } else {
            fotoCanchapath = "/images/cancha-default.jpg"; // tu recurso estático
        }

        model.addAttribute("encuentro", encuentro);
        model.addAttribute("fotoCanchapath", fotoCanchapath);

        return "auth/home";
    }
}
