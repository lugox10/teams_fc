package com.lugo.teams_fc.infrastructure.controller.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.MatchResumenDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("web/adminHome/admin")
public class AdminPanelController {

    private final MatchService matchService;
    private final PlayerService playerService;
    private final ParticipationService participationService;
    private final TeamService teamService;

    public AdminPanelController(MatchService matchService,
                                PlayerService playerService,
                                ParticipationService participationService,
                                TeamService teamService) {
        this.matchService = matchService;
        this.playerService = playerService;
        this.participationService = participationService;
        this.teamService = teamService;
    }

    // 👑 Dashboard
    @GetMapping("/panel")
    public String adminDashboard(Model model,
                                 @AuthenticationPrincipal UserDetailsImpl userDetails) {
        try {
            model.addAttribute("match",
                    matchService.verEncuentroSegunCrud().orElse(null));
        } catch (ResponseStatusException e) {
            model.addAttribute("match", null); // si no hay encuentro, seguimos sin drama
        }

        model.addAttribute("jugadores", playerService.findAll());

        // 📣 Datos del admin logueado
        PlayerDTO admin = playerService.findByUsername(userDetails.getUsername());
        model.addAttribute("usuarioActual", admin);

        return "admin/adminPanel";
    }

    // 📅 Historial de encuentros
    @GetMapping("/encuentros")
    public String listarEncuentros(
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            Model model) {

        LocalDate d = desde != null ? LocalDate.parse(desde) : LocalDate.now().minusDays(30);
        LocalDate h = hasta != null ? LocalDate.parse(hasta) : LocalDate.now();

        List<MatchResumenDTO> lista = matchService.obtenerEncuentrosEntreFechas(d, h);
        model.addAttribute("encuentros", lista);
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        return "admin/lista-encuentros";
    }

    // ✏️ Form nuevo encuentro
    @GetMapping("/crear-encuentro")
    public String showFormNuevoEncuentro(Model model) {
        model.addAttribute("matchDTO", new MatchDTO());
        return "admin/form-crear-encuentro";
    }

    @PostMapping("/crear-encuentro")
    public String crearEncuentro(
            @Valid @ModelAttribute MatchDTO matchDTO,
            BindingResult result,
            @RequestParam(name = "fotoCancha", required = false) MultipartFile file,
            Model model) {

        if (result.hasErrors()) {
            return "admin/form-crear-encuentro";
        }

        // 🔐 Guardar imagen si se subió
        if (file != null && !file.isEmpty()) {
            try {
                String nombreArchivo = "cancha_" + System.currentTimeMillis() + ".jpg";
                Path ruta = Paths.get("uploads").resolve(nombreArchivo);
                Files.createDirectories(ruta.getParent());
                Files.write(ruta, file.getBytes());

                // Podés guardar `nombreArchivo` como metadata del encuentro,
                // pero SIN ponerlo en el DTO si no querés.

                System.out.println("📸 Imagen guardada: " + ruta);
            } catch (IOException e) {
                e.printStackTrace();
                model.addAttribute("errorArchivo", "No se pudo subir la imagen.");
                return "admin/form-crear-encuentro";
            }
        }

        // 🎯 Crear el encuentro
        matchService.crearEncuentro(matchDTO);
        return "redirect:/web/adminHome/admin/panel";
    }


    // 🔒 Cerrar encuentro actual
    @PostMapping("/cerrar-encuentro")
    public String cerrarEncuentroActual(Model model) {
        MatchDetalleDTO cerrado = matchService.cerrarEncuentroActual();
        model.addAttribute("detalle", cerrado);
        return "admin/encuentro-finalizado";
    }

    // 🧑‍🤝‍🧑 Listar jugadores
    @GetMapping("/jugadores")
    public String listarJugadores(
            @RequestParam(required = false) String query,
            Model model) {

        List<PlayerDTO> jugadores = (query == null || query.isBlank())
                ? playerService.findAll()
                : playerService.searchByUsernameOrName(query);

        model.addAttribute("jugadores", jugadores);
        return "admin/jugadores";
    }

    // ➕ Confirmar / ❌ Cancelar participación (admin)
    @PostMapping("/confirmar")
    public String confirmar(@RequestParam String username,
                            @RequestParam String posicion) {
        participationService.adminConfirmarParticipacion(username, posicion);
        return "redirect:/web/admin/jugadores?ok";
    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam String username) {
        participationService.adminCancelarParticipacion(username);
        return "redirect:/web/admin/jugadores?cancelado";
    }

    // 📊 Detalle de encuentro
    @GetMapping("/detalle/{id}")
    public String detalleEncuentro(@PathVariable Long id, Model model) {
        model.addAttribute("detalle", matchService.obtenerDetalleDelEncuentro(id));
        return "admin/detalle-encuentro";
    }
}
