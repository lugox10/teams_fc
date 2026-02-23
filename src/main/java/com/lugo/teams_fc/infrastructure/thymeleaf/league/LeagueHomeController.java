package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.service.LeagueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class LeagueHomeController {

    private final LeagueService leagueService;

    @GetMapping("/")
    public String homeLeague(Model model) {
        List<LeagueDTO> ligas = leagueService.getPublicLeagues();
        model.addAttribute("ligas", ligas);
        return "leagues/home-leagues";
    }
}