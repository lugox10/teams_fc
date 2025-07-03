package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PersonalDataDTO;

import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.model.RoleType;
import jakarta.validation.Valid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Controller
public class RegistroWebController {

    private final PlayerServiceImpl playerServiceImpl;

    public RegistroWebController(PlayerServiceImpl playerServiceImpl) {
        this.playerServiceImpl = playerServiceImpl;
    }

    @GetMapping("/web/registro")
    public String mostrarFormularioRegistro(Model model) {
        PlayerDTO player = new PlayerDTO();
        player.setPersonalData(new PersonalDataDTO()); // ← ¡CLAVE!

        model.addAttribute("player", player);
        model.addAttribute("positions", PlayingPosition.values());
        return "registro";
    }

    @PostMapping("/web/registro")
    public String procesarRegistro(@ModelAttribute("player") @Valid PlayerDTO dto, Model model) {
        if (playerServiceImpl.findByUsernameIgnoreCase(dto.getUserName()).isPresent()) {
            model.addAttribute("error", "El nombre de usuario ya está en uso");
            model.addAttribute("positions", PlayingPosition.values());
            return "registro";
        }


        String encodedPassword = new BCryptPasswordEncoder()
                .encode(dto.getPersonalData().getPassword());
        dto.getPersonalData().setPassword(encodedPassword);

        dto.setRegistrationDate(LocalDateTime.now());
        dto.setRole(RoleType.USER);

        playerServiceImpl.save(dto);

        return "redirect:/web/login";
    }
}
