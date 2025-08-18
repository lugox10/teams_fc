package com.lugo.teams_fc.infrastructure.thymeleaf.auth;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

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

    // Responde a /teams-fc y /teams-fc/
    @GetMapping({"", "/"})
    public String home(Model model) {
        System.out.println("🔹 HomePublicoController.home() llamado");
        SeeCurrentMeetingDTO encuentro = obtenerEncuentroSeguro();
        System.out.println("🔹 Encuentro DTO devuelto: " + encuentro);

        model.addAttribute("encuentro", encuentro);
        model.addAttribute("fotoCanchapath", obtenerRutaFotoCancha(encuentro));
        model.addAttribute("mensaje", encuentro.isSinEncuentro() ? MENSAJE_SIN_ENCUENTRO : null);

        return "auth/home";
    }

    // Método seguro para obtener DTO
    private SeeCurrentMeetingDTO obtenerEncuentroSeguro() {
        System.out.println("🔹 obtenerEncuentroSeguro() llamado");
        SeeCurrentMeetingDTO dto = matchService.verEncuentroActual();
        System.out.println("🔹 verEncuentroActual() devuelve: " + dto);
        if (dto == null) {
            dto = new SeeCurrentMeetingDTO();
            dto.setSinEncuentro(true);
            System.out.println("🔹 Se creó DTO vacío porque verEncuentroActual() devolvió null");
        }
        return dto;
    }

    // Ruta de foto con default
    private String obtenerRutaFotoCancha(SeeCurrentMeetingDTO encuentro) {
        if (encuentro == null || encuentro.isSinEncuentro()) {
            return RUTA_IMAGEN_DEFAULT;
        }
        String foto = encuentro.getFotoCancha();
        return (foto == null || foto.isBlank()) ? RUTA_IMAGEN_DEFAULT : "/uploads/" + foto;
    }
}
