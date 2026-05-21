package com.lugo.teams_fc.infrastructure.thymeleaf.league;

import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.application.service.services.LeagueService;
import com.lugo.teams_fc.domain.model.LeagueVisibility;
import com.lugo.teams_fc.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Controller
@RequestMapping("/web/leagues/public")
@RequiredArgsConstructor
public class PublicLeagueController {

    private final LeagueService leagueService;

    @GetMapping("/{id}")
    public String verLigaPublica(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetailsImpl user,
                                 Model model) {

        LeagueDTO liga = leagueService.getPublicLeagueById(id);

        // Validar acceso según visibilidad
        if (liga.getVisibility() == LeagueVisibility.PRIVATE) {
            // Liga privada: solo miembros pueden acceder
            if (user == null) {
                log.warn("Intento de acceso a liga privada {} sin autenticación", id);
                return "redirect:/web/login?ligaId=" + id + "&error=private_league";
            }

            // ✅ CORRECTO: usar user.getPlayer().getId()
            boolean isMember = leagueService.isUserMemberOfLeague(user.getPlayer().getId(), id);
            if (!isMember) {
                log.warn("Usuario {} intentó acceder a liga privada {} sin ser miembro",
                        user.getUsername(), id);
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No eres miembro de esta liga privada.");
            }
        }

        // Si es pública o el usuario es miembro, mostrar detalle
        List<UserLeagueDTO> miembros = leagueService.getPublicLeagueMembers(id);
        model.addAttribute("liga", liga);
        model.addAttribute("miembros", miembros);

        return "leagues/detalle";
    }
}