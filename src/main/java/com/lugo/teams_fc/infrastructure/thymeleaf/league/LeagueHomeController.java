package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.service.LeagueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/")
public class LeagueHomeController {

    private final LeagueService leagueService;
    @GetMapping("/")
    public String home(@RequestParam(required = false) String buscar, Model model) {
        List<LeagueDTO> ligas = leagueService.searchLeagues(buscar); // ahora devuelve todas
        model.addAttribute("ligas", ligas);
        return "leagues/home-leagues";
    }


    }