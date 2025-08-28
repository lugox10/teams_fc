package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping ("web/adminHome/admin")
public class AdminPanelController {

    private final MatchService matchService;
    private final FileStorageService fileStorageService;
    private final PlayerService playerService;
    private final ParticipationService participationService;
    private final TeamService teamService;
    private final MatchMapper matchMapper;

    public AdminPanelController (MatchService matchService, FileStorageService fileStorageService, PlayerService playerService, ParticipationService participationService, TeamService teamService, MatchMapper matchMapper) {
        this.matchService = matchService;
        this.fileStorageService = fileStorageService;
        this.playerService = playerService;
        this.participationService = participationService;
        this.teamService = teamService;
        this.matchMapper = matchMapper;
    }


    @GetMapping("/panel")
    public String adminDashboard(Model model, @AuthenticationPrincipal UserDetailsImpl userDetails) {
        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();
        String fotoPath = null;

        if (optionalMatch.isPresent()) {
            Match match = optionalMatch.get();
            model.addAttribute("match", match);
            model.addAttribute("jugadoresConfirmados", matchService.listarConfirmadosDelEncuentroActual());

            // === Aquí va la lógica robusta para construir fotoCanchapath ===
            if (match.getFotoCancha() != null
                    && !match.getFotoCancha().isBlank()
                    && !"null".equalsIgnoreCase(match.getFotoCancha())) {

                String raw = match.getFotoCancha().trim();

                // Si ya es URL absoluta o empieza con slash, úsalo tal cual
                if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("/")) {
                    fotoPath = raw;
                } else {
                    fotoPath = "/uploads/" + raw;
                }
            }
            // =================================================================
        } else {
            model.addAttribute("match", null);
            model.addAttribute("jugadoresConfirmados", Collections.emptyList());
        }

        // <-- LA CLAVE: siempre agregar fotoCanchapath aunque sea null
        model.addAttribute("fotoCanchapath", fotoPath);

        model.addAttribute("jugadores", playerService.findAll());
        model.addAttribute("usuarioActual", playerService.findByUsername(userDetails.getUsername()));

        return "admin/adminPanel";
    }






    @GetMapping ("/encuentros")
    public String listarEncuentros (@RequestParam (required = false) String desde, @RequestParam (required = false) String hasta, Model model) {

        LocalDate d = desde != null ? LocalDate.parse (desde) : LocalDate.now ().minusDays (30);
        LocalDate h = hasta != null ? LocalDate.parse (hasta) : LocalDate.now ();

        List<MatchResumenDTO> lista = matchService.obtenerEncuentrosEntreFechas (d, h);
        model.addAttribute ("encuentros", lista);
        model.addAttribute ("desde", d);
        model.addAttribute ("hasta", h);
        return "admin/lista-encuentros";
    }


    @GetMapping("/crear-encuentro")
    public String showFormNuevoEncuentro(Model model, RedirectAttributes redirectAttributes) {
        Optional<Match> existente = matchService.verEncuentroSegunCrud();

        if (existente.isPresent() && existente.get().getEstado() == EstadoEncuentro.ACTUAL) {
            redirectAttributes.addFlashAttribute("errorGeneral", "⚠️ Ya existe un encuentro activo. Cerralo antes de crear otro.");
            return "redirect:/web/adminHome/admin/panel";
        }

        model.addAttribute("matchDTO", new MatchDTO());
        return "admin/form-crear-encuentro";
    }


    @PostMapping("/crear-encuentro")
    public String crearEncuentro(@Valid @ModelAttribute MatchDTO matchDTO,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {

        System.out.println("🔍 POST /crear-encuentro recibido");
        System.out.println("📦 DTO: " + matchDTO);
        System.out.println("❌ Errores en formulario? " + result.hasErrors());

        if (result.hasErrors()) {
            model.addAttribute("errorGeneral", "⚠️ Revisá los campos del formulario.");
            return "admin/form-crear-encuentro";
        }

        MultipartFile file = matchDTO.getFotoCancha();

        if (file != null && !file.isEmpty()) {
            try {
                String subcarpeta = "canchas";
                String nombreDeseado = "cancha_" + matchDTO.getJornada().replaceAll("\\s+", "_");
                String rutaRelativa = fileStorageService.guardarArchivo(file, subcarpeta, nombreDeseado);
                matchDTO.setRutaFotoCancha(rutaRelativa);
            } catch (IOException e) {
                e.printStackTrace();
                model.addAttribute("errorArchivo", "❌ No se pudo subir la imagen.");
                return "admin/form-crear-encuentro";
            }
        }

        try {
            matchService.crearEncuentro(matchDTO);
            redirectAttributes.addFlashAttribute("toastMessage", "✅ Encuentro creado con éxito, crack.");
            redirectAttributes.addFlashAttribute("toastType", "success");
            return "redirect:/web/adminHome/admin/panel";

        } catch (Exception e) {
            model.addAttribute("errorGeneral", "❌ Ocurrió un error inesperado: " + e.getMessage());
            return "admin/form-crear-encuentro";
        }
    }

    @GetMapping ("/editar-encuentro")
    public String mostrarFormularioEdicion (Model model) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud ();

        if (optional.isEmpty () || optional.get ().getEstado () != EstadoEncuentro.ACTUAL) {
            model.addAttribute ("error", "❌ No hay encuentro activo para editar.");
            return "redirect:/web/adminHome/admin/panel";
        }

        Match actual = optional.get ();
        MatchDTO dto = matchMapper.toDTO (actual);// ✅ CORREGIDO
        model.addAttribute ("matchDTO", dto);
        return "admin/form-editar-encuentro";
    }


    @PostMapping ("/editar-encuentro")
    public String editarEncuentro (@Valid @ModelAttribute MatchDTO matchDTO, BindingResult result, Model model, RedirectAttributes redirectAttributes) {

        if (result.hasErrors ()) {
            model.addAttribute ("errorGeneral", "⚠️ Revisá los campos del formulario.");
            return "admin/form-editar-encuentro";
        }

        MultipartFile file = matchDTO.getFotoCancha ();
        if (file != null && ! file.isEmpty ()) {
            try {
                String ruta = fileStorageService.guardarArchivo (file, "canchas", "cancha_" + matchDTO.getJornada ().replaceAll ("\\s+", "_"));
                matchDTO.setRutaFotoCancha (ruta);
            } catch (IOException e) {
                model.addAttribute ("errorArchivo", "❌ No se pudo subir la imagen.");
                return "admin/form-editar-encuentro";
            }
        }

        try {
            Optional<Match> optional = matchService.verEncuentroSegunCrud ();
            if (optional.isEmpty ()) {
                redirectAttributes.addFlashAttribute ("errorGeneral", "❌ No hay encuentro actual para editar.");
                return "redirect:/web/adminHome/admin/panel";
            }

            Long id = optional.get ().getId ();
            matchService.actualizarEncuentro (id, matchDTO);

            redirectAttributes.addFlashAttribute("toastMessage", "✅ Encuentro actualizado con éxito.");
            redirectAttributes.addFlashAttribute("toastType", "success");

            return "redirect:/web/adminHome/admin/panel";
        } catch (Exception e) {
            model.addAttribute ("errorGeneral", "❌ Ocurrió un error inesperado: " + e.getMessage ());
            return "admin/form-editar-encuentro";
        }
    }


    @PostMapping("/procesar-estadisticas")
    public String procesarEstadisticas(
            @ModelAttribute EncuentroCierreDTO cierreDTO,
            @RequestParam String accion,
            RedirectAttributes redirectAttributes
    ) {
        if ("cerrar".equals(accion)) {      // <-- coincidir con el name/value del botón
            matchService.cerrarYRegistrarEstadisticas(cierreDTO.getEncuentroId(), cierreDTO);
            redirectAttributes.addFlashAttribute("toastMessage", "🏁 Encuentro cerrado con estadísticas registradas.");
            redirectAttributes.addFlashAttribute("toastType", "success");

        } else {
            matchService.guardarEstadisticasDelEncuentro(cierreDTO.getEncuentroId(), cierreDTO);
            redirectAttributes.addFlashAttribute("toastMessage", "✅ Estadísticas guardadas sin cerrar el encuentro.");
            redirectAttributes.addFlashAttribute("toastType", "info");

        }

        return "redirect:/web/adminHome/admin/panel";
    }

    @GetMapping("/public/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,LocalDate hasta,

            Model model) {

        if (desde != null && hasta != null) {
            List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechas(desde, hasta);
            model.addAttribute("encuentros", encuentros);
        }

        return "public/encuentros/busqueda-entre-fechas";
    }

    //  DETALLE HISTÓRICO DEL ENCUENTRO (PÚBLICO)
    @GetMapping("/public/encuentro/detalle/{id}")
    public String verDetalleHistorico(@PathVariable Long id, Model model) {
        MatchDetalleDTO detalle = matchService.obtenerDetalleDelEncuentro(id);

        model.addAttribute("detalle", detalle);
        model.addAttribute("totalGoles", detalle.getJugadores().stream().mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum());
        model.addAttribute("totalAsistencias", detalle.getJugadores().stream().mapToInt(ParticipationPlayerDTO::getAsistencias).sum());

        // 🏅 Determinar máximos
        detalle.getJugadores().stream()
                .max((a, b) -> Integer.compare(a.getGolesMarcados(), b.getGolesMarcados()))
                .ifPresent(j -> model.addAttribute("maxGoleador", j));

        detalle.getJugadores().stream()
                .max((a, b) -> Integer.compare(a.getAsistencias(), b.getAsistencias()))
                .ifPresent(j -> model.addAttribute("maxAsistidor", j));

        return "public/encuentros/detalle-historico";
    }

    @GetMapping ("/detalle/{id}")
    public String detalleEncuentro (@PathVariable Long id, Model model) {
        model.addAttribute ("detalle", matchService.obtenerDetalleDelEncuentro (id));
        return "admin/detalle-encuentro";
    }


    @GetMapping ("/jugadores")
    public String listarJugadores (@RequestParam (required = false) String query, Model model) {

        List<PlayerDTO> jugadores = ( query == null || query.isBlank () ) ? playerService.findAll () : playerService.searchByUsernameOrNameOrLastName(query);

        model.addAttribute ("jugadores", jugadores);
        return "admin/jugadores";
    }

    // ➕ Confirmar / ❌ Cancelar participación (admin)
    @PostMapping ("/confirmar")
    public String confirmar (@RequestParam String username, @RequestParam String posicion) {
        participationService.adminConfirmarParticipacion (username, posicion);
        return "redirect:/web/admin/jugadores?ok";
    }

    @PostMapping ("/cancelar")
    public String cancelar (@RequestParam String username) {
        participationService.adminCancelarParticipacion (username);
        return "redirect:/web/admin/jugadores?cancelado";
    }



}
