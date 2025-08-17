package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Objects;


@Controller
@RequestMapping("/")
public class HomePublicoController {
    private static final Logger logger = LoggerFactory.getLogger(HomePublicoController.class);
    private static final String RUTA_IMAGEN_DEFAULT = "/images/cancha-default.jpg";

    private final MatchService matchService;

    public HomePublicoController(MatchService matchService) {
        this.matchService = Objects.requireNonNull(matchService);
    }

    @GetMapping("/")
    public String home(Model model) {
        try {
            // ✅ Add the fragment here
            SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
            if (encuentro.isSinEncuentro()) {
                // Handle no active match - already does this naturally
            }

            model.addAttribute("encuentro", encuentro);
            model.addAttribute("fotoCanchapath", obtenerRutaFotoCancha(encuentro));
            return "auth/home";
        } catch (Exception e) {
            logger.error("Error en página principal", e);
            model.addAttribute("error", "Error al cargar la página");
            return "error";
        }
    }

    // ✅ Add null safety to this method
    private String obtenerRutaFotoCancha(SeeCurrentMeetingDTO encuentro) {
        if (encuentro == null || encuentro.isSinEncuentro()) {
            return RUTA_IMAGEN_DEFAULT;
        }
        return (!encuentro.isSinEncuentro() &&
                encuentro.getFotoCancha() != null &&
                !encuentro.getFotoCancha().isEmpty())
                ? "/uploads/" + encuentro.getFotoCancha()
                : RUTA_IMAGEN_DEFAULT;
    }

    private SeeCurrentMeetingDTO obtenerEncuentroActual() {
        try {
            SeeCurrentMeetingDTO encuentro = matchService.verEncuentroActual();
            return encuentro != null ? encuentro : crearDtoSinEncuentro();
        } catch (Exception e) {
            logger.warn("Error obteniendo encuentro actual", e);
            return crearDtoSinEncuentro();
        }
    }

    private SeeCurrentMeetingDTO crearDtoSinEncuentro() {
        SeeCurrentMeetingDTO dto = new SeeCurrentMeetingDTO();
        dto.setSinEncuentro(true);
        return dto;
    }


}