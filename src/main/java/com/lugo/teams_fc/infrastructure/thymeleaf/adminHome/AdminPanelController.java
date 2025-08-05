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
import com.lugo.teams_fc.infrastructure.storage.FileStorageService;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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


    public AdminPanelController (MatchService matchService, FileStorageService fileStorageService, PlayerService playerService, ParticipationService participationService, TeamService teamService) {
        this.matchService = matchService;
        this.fileStorageService = fileStorageService;
        this.playerService = playerService;
        this.participationService = participationService;
        this.teamService = teamService;
    }


    // 👑 Dashboard
    @GetMapping ("/panel")
    public String adminDashboard (Model model, @AuthenticationPrincipal UserDetailsImpl userDetails) {
        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud ();

        if (optionalMatch.isPresent ()) {
            Match match = optionalMatch.get ();
            model.addAttribute ("match", match);

            // Solo si hay encuentro actual cargamos confirmados
            List<JugadorParaRegistroDTO> jugadoresConfirmados = matchService.listarConfirmadosDelEncuentroActual ();
            model.addAttribute ("jugadoresConfirmados", jugadoresConfirmados);
        } else {
            model.addAttribute ("match", null);
            model.addAttribute ("jugadoresConfirmados", Collections.emptyList ());
        }

        model.addAttribute ("jugadores", playerService.findAll ());

        // Datos del admin logueado
        PlayerDTO admin = playerService.findByUsername (userDetails.getUsername ());
        model.addAttribute ("usuarioActual", admin);

        return "admin/adminPanel";
    }


    // 📅 Historial de encuentros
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

    // ✏️ Form nuevo encuentro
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


    @PostMapping ("/crear-encuentro")
    public String crearEncuentro (@Valid @ModelAttribute MatchDTO matchDTO, BindingResult result, Model model, RedirectAttributes redirectAttributes) {

        System.out.println ("🔍 POST /crear-encuentro recibido");
        System.out.println ("📦 DTO: " + matchDTO);
        System.out.println ("❌ Errores en formulario? " + result.hasErrors ());

        if (result.hasErrors ()) {
            model.addAttribute ("errorGeneral", "⚠️ Revisá los campos del formulario.");
            return "admin/form-crear-encuentro";
        }

        // ✅ Manejo del archivo desde el DTO directamente
        MultipartFile file = matchDTO.getFotoCancha ();

        if (file != null && ! file.isEmpty ()) {
            try {
                String rutaRelativa = fileStorageService.guardarArchivo (file, "canchas");
                matchDTO.setRutaFotoCancha (rutaRelativa); // 🔥 Esto se guarda en la entidad
            } catch (IOException e) {
                e.printStackTrace ();
                model.addAttribute ("errorArchivo", "❌ No se pudo subir la imagen.");
                return "admin/form-crear-encuentro";
            }
        }

        try {
            matchService.crearEncuentro (matchDTO);
            redirectAttributes.addFlashAttribute ("mensajeExito", "✅ Encuentro creado con éxito, crack.");
            return "redirect:/web/adminHome/admin/panel";
        } catch (Exception e) {
            model.addAttribute ("errorGeneral", "❌ Ocurrió un error inesperado: " + e.getMessage ());
            return "admin/form-crear-encuentro";
        }
    }


    // 🔁 GET: mostrar formulario con datos precargados
    @GetMapping ("/editar-encuentro")
    public String mostrarFormularioEdicion (Model model) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud ();

        if (optional.isEmpty () || optional.get ().getEstado () != EstadoEncuentro.ACTUAL) {
            model.addAttribute ("error", "❌ No hay encuentro activo para editar.");
            return "redirect:/web/adminHome/admin/panel";
        }

        Match actual = optional.get ();
        MatchDTO dto = MatchMapper.toDto (actual); // ✅ CORREGIDO
        model.addAttribute ("matchDTO", dto);
        return "admin/form-editar-encuentro";
    }

    // ✅ POST: procesar edición con foto opcional
    @PostMapping ("/editar-encuentro")
    public String editarEncuentro (@Valid @ModelAttribute MatchDTO matchDTO, BindingResult result, Model model, RedirectAttributes redirectAttributes) {

        if (result.hasErrors ()) {
            model.addAttribute ("errorGeneral", "⚠️ Revisá los campos del formulario.");
            return "admin/form-editar-encuentro";
        }

        MultipartFile file = matchDTO.getFotoCancha ();
        if (file != null && ! file.isEmpty ()) {
            try {
                String ruta = fileStorageService.guardarArchivo (file, "canchas");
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

            redirectAttributes.addFlashAttribute ("mensajeExito", "✅ Encuentro actualizado con éxito.");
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
            redirectAttributes.addFlashAttribute("mensajeExito","🏁 Encuentro cerrado…");
        } else {
            matchService.guardarEstadisticasDelEncuentro(cierreDTO.getEncuentroId(), cierreDTO);
            redirectAttributes.addFlashAttribute("mensajeExito","✅ Estadísticas guardadas…");
        }
        return "redirect:/web/adminHome/admin/panel";
    }



    // 🟢 PÁGINA DE HISTORIAL DE ENCUENTROS (PÚBLICO)
    @GetMapping("/public/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        if (desde != null && hasta != null) {
            List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechas(desde, hasta);
            model.addAttribute("encuentros", encuentros);
        }

        return "public/encuentros/busqueda-entre-fechas";
    }

    // 🔍 DETALLE HISTÓRICO DEL ENCUENTRO (PÚBLICO)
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



    // 📊 Detalle de encuentro
    @GetMapping ("/detalle/{id}")
    public String detalleEncuentro (@PathVariable Long id, Model model) {
        model.addAttribute ("detalle", matchService.obtenerDetalleDelEncuentro (id));
        return "admin/detalle-encuentro";
    }





    // 🧑‍🤝‍🧑 Listar jugadores
    @GetMapping ("/jugadores")
    public String listarJugadores (@RequestParam (required = false) String query, Model model) {

        List<PlayerDTO> jugadores = ( query == null || query.isBlank () ) ? playerService.findAll () : playerService.searchByUsernameOrName (query);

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
