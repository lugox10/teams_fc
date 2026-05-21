package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/")
public class LeagueHomeController {

    private final LeagueService leagueService;

    @GetMapping("/")
    public String home(@RequestParam(required = false) String buscar,
                       @AuthenticationPrincipal UserDetailsImpl user,
                       Model model) {

        List<LeagueDTO> ligas = leagueService.searchLeagues(buscar);

        // LOG PARA DEBUG
        for (LeagueDTO liga : ligas) {
            log.info("Liga: {}, Visibilidad: {}", liga.getName(), liga.getVisibility());
        }

        model.addAttribute("ligas", ligas);
        model.addAttribute("isAuthenticated", user != null);

        if (user != null) {
            model.addAttribute("currentUserId", user.getPlayer().getId());
        } else {
            model.addAttribute("currentUserId", null);
        }

        return "leagues/home-leagues";
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}