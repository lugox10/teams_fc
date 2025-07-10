package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.PlayerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
@RequestMapping("/web/admin")
public class AdminPlayerController {

    private final PlayerService playerService;

    public AdminPlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping("/jugadores")
    public String gestionarJugadores(
            Model model,
            @RequestParam("page") Optional<Integer> page,
            @RequestParam("size") Optional<Integer> size,
            @RequestParam("search") Optional<String> search) {

        int currentPage = page.orElse(1);
        int pageSize = size.orElse(10);
        String searchQuery = search.orElse("");

        Page<PlayerDTO> playersPage;

       // if (!searchQuery.isEmpty()) {
       //     playersPage = playerService.searchPlayers(searchQuery, PageRequest.of(currentPage - 1, pageSize));
       // } else {
       //     playersPage = playerService.findAllPlayers(PageRequest.of(currentPage - 1, pageSize));
       // }
//
       // model.addAttribute("playersPage", playersPage);
       // model.addAttribute("searchQuery", searchQuery);

        return "admin/gestion-jugadores";
    }
}