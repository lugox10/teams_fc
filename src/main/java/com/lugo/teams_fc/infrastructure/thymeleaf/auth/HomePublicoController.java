package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("")
public class HomePublicoController {

    private static final Logger logger = LoggerFactory.getLogger(HomePublicoController.class);

    private static final String RUTA_IMAGEN_DEFAULT = "/images/cancha-default.jpg";
    private static final String MENSAJE_SIN_ENCUENTRO = "⚠️ No hay encuentros activos en este momento";

    private final MatchService matchService;

    public HomePublicoController(MatchService matchService) {
        this.matchService = matchService;
    }

    /**
     * Muestra la home pública con el encuentro actual si existe.
     * Responde a /teams-fc y /teams-fc/
     */
    @GetMapping({"", "/"})
    public String home(Model model) {
        SeeCurrentMeetingDTO encuentro = null;
        try {
            encuentro = matchService.verEncuentroActual();
        } catch (ResponseStatusException ex) {
            // Si el servicio lanza 404, lo convertimos en vista pública con mensaje
            model.addAttribute("mensaje", ex.getReason() != null ? ex.getReason() : MENSAJE_SIN_ENCUENTRO);
        } catch (Exception ex) {
            model.addAttribute("mensaje", MENSAJE_SIN_ENCUENTRO);
        }

        boolean hayEncuentro = encuentro != null && encuentro.getEquipos() != null && !encuentro.getEquipos().isEmpty();
        model.addAttribute("encuentro", encuentro);
        model.addAttribute("fotoCanchapath", encuentro != null && encuentro.getFotoCancha() != null && !encuentro.getFotoCancha().isEmpty()
                ? encuentro.getFotoCancha() : RUTA_IMAGEN_DEFAULT);
        model.addAttribute("mensaje", model.getAttribute("mensaje") == null ? (hayEncuentro ? null : MENSAJE_SIN_ENCUENTRO) : model.getAttribute("mensaje"));

        return "auth/home";
    }

}
