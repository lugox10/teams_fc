package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.application.service.LeagueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/web/leagues/public")
@RequiredArgsConstructor
public class PublicLeagueController {

    private final LeagueService leagueService;

    @GetMapping("/{id}")
    public String verLigaPublica(@PathVariable Long id, Model model) {
        LeagueDTO liga = leagueService.getPublicLeagueById(id);      // ← método público
        List<UserLeagueDTO> miembros = leagueService.getPublicLeagueMembers(id); // ← método público (debes agregarlo)
        model.addAttribute("liga", liga);
        model.addAttribute("miembros", miembros);
        return "leagues/detalle"; // ← vista para mostrar detalles de la liga pública
    }
}