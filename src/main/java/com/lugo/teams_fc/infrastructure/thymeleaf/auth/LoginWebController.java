package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.service.services.LeagueService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
public class LoginWebController {

    private final LeagueService leagueService;

    public LoginWebController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @GetMapping("/web/login")
    public String login(@RequestParam(required = false) Long ligaId, Model model) {
        log.info("Acceso a login con ligaId: {}", ligaId);
        if (ligaId != null) {
            try {
                // Usar método público
                LeagueDTO liga = leagueService.getPublicLeagueById(ligaId);
                model.addAttribute("liga", liga);
                log.info("Liga cargada: {}, logoPath: {}", liga.getName(), liga.getLogoPath());
            } catch (Exception e) {
                log.error("Error al cargar la liga con ID {}: {}", ligaId, e.getMessage());
            }
        }
        return "auth/login";
    }
}