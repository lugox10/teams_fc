package com.lugo.teams_fc.infrastructure.controller.thymeleaf;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/web/user")
public class HomePlayerController {

    private final MatchService matchService;
    private final ParticipationService participationService;

    public HomePlayerController(MatchService matchService,
                                ParticipationService participationService) {
        this.matchService = matchService;
        this.participationService = participationService;
    }


    @GetMapping("/home")
    public String home(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("nombre", user.getPlayer().getName());
        model.addAttribute("rol", user.getPlayer().getRole());
        return "homePlayer";
    }

    @GetMapping("/web/public/encuentro-actual")
    public String verEncuentroActual(Model model) {
        SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
        model.addAttribute("encuentro", encuentro);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            model.addAttribute("username", auth.getName());
            model.addAttribute("isAdmin", auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        } else {
            model.addAttribute("username", null);
            model.addAttribute("isAdmin", false);
        }

        return "web/encuentro-actual";
    }


    @GetMapping("/form/confirmar")
    public String mostrarFormularioConfirmacion(Model model) {
        model.addAttribute("posiciones", participationService.obtenerPosicionesDisponiblesDelEncuentroActual());
        return "confirmar-participacion";
    }


    @PostMapping("/confirmar")
    public String confirmar(@AuthenticationPrincipal UserDetailsImpl user,
                            @RequestParam("posicion") String posicion) {
        ParticipationConfirmationDTO dto = new ParticipationConfirmationDTO(posicion);
        participationService.confirmarParticipacion(user.getPlayer().getUserName(), dto);
        return "redirect:/web/user/home?ok";
    }


    @GetMapping("/estado")
    public String verEstadoParticipacion(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(user.getPlayer().getUserName());
        model.addAttribute("estado", estado);
        return "estado-participacion";
    }


    @GetMapping("/perfil")
    public String verPerfil(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("player", user.getPlayer());
        return "perfil";
    }
}
