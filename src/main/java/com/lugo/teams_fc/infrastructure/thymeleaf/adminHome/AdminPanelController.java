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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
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


    // ======================
    // CREAR ENCUENTRO
    // ======================

    @GetMapping("/crear-encuentro")
    public String mostrarFormCrear(Model model, RedirectAttributes redirectAttrs) {
        Optional<Match> existente = matchService.verEncuentroSegunCrud();

        if (existente.isPresent() && existente.get().getEstado() == EstadoEncuentro.ACTUAL) {
            redirectAttrs.addFlashAttribute("errorGeneral", "⚠️ Ya existe un encuentro ACTUAL. Cerralo antes de crear otro.");
            return "redirect:/web/adminHome/admin/panel";
        }

        // Preparamos DTO vacío con defaults
        MatchDTO dto = new MatchDTO();
        dto.setEstado(EstadoEncuentro.ACTUAL);
        dto.setGolesEquipoA(0);
        dto.setGolesEquipoB(0);
        dto.setEquipoA(new MatchDTO.EquiposDTO());
        dto.setEquipoB(new MatchDTO.EquiposDTO());

        model.addAttribute("matchDTO", dto);
        return "admin/form-crear-encuentro";
    }

    @PostMapping("/crear-encuentro")
    public String crearEncuentro(@Valid @ModelAttribute("matchDTO") MatchDTO dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttrs) {
        if (result.hasErrors()) {
            model.addAttribute("errorGeneral", "⚠️ Revisá los campos del formulario.");
            return "admin/form-crear-encuentro";
        }

        // Validaciones básicas
        if (dto.getEquipoA() == null || dto.getEquipoA().getNombre().isBlank()) {
            model.addAttribute("errorGeneral", "⚠️ El Equipo A necesita un nombre.");
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoB() == null || dto.getEquipoB().getNombre().isBlank()) {
            model.addAttribute("errorGeneral", "⚠️ El Equipo B necesita un nombre.");
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoA().getNombre().equalsIgnoreCase(dto.getEquipoB().getNombre())) {
            model.addAttribute("errorGeneral", "⚠️ Equipo A y Equipo B no pueden llamarse igual.");
            return "admin/form-crear-encuentro";
        }

        if (dto.getFecha() == null || dto.getFecha().isBefore(LocalDate.now())) {
            model.addAttribute("errorGeneral", "⚠️ La fecha es obligatoria y no puede ser en el pasado.");
            return "admin/form-crear-encuentro";
        }
        if (dto.getHoraInicio() == null) {
            model.addAttribute("errorGeneral", "⚠️ La hora de inicio es obligatoria.");
            return "admin/form-crear-encuentro";
        }

        // Defaults de seguridad
        if (dto.getGolesEquipoA() == null) dto.setGolesEquipoA(0);
        if (dto.getGolesEquipoB() == null) dto.setGolesEquipoB(0);
        if (dto.getEstado() == null) dto.setEstado(EstadoEncuentro.ACTUAL);

        // Validación: no debe haber otro ACTUAL
        if (matchService.verEncuentroSegunCrud()
                .filter(m -> m.getEstado() == EstadoEncuentro.ACTUAL)
                .isPresent()) {
            model.addAttribute("errorGeneral", "⚠️ Ya hay un encuentro ACTUAL. Cerralo o cancelalo primero.");
            return "admin/form-crear-encuentro";
        }

        // Validación de solapamiento horario
        try {
            List<Match> todos = matchService.listarTodosLosEncuentros();
            LocalTime newStart = dto.getHoraInicio();
            LocalTime newEnd = newStart.plusMinutes(dto.getDuracion());

            boolean conflict = todos.stream()
                    .filter(m -> dto.getFecha().equals(m.getFecha()))
                    .anyMatch(m -> {
                        if (m.getHoraInicio() == null) return false;
                        LocalTime start = m.getHoraInicio();
                        LocalTime end = start.plusMinutes(m.getDuracion() <= 0 ? 60 : m.getDuracion());
                        return newStart.isBefore(end) && start.isBefore(newEnd);
                    });

            if (conflict) {
                model.addAttribute("errorGeneral", "⚠️ Ese horario se solapa con otro encuentro.");
                return "admin/form-crear-encuentro";
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            // ⚠️ No bloquea, solo avisa en logs
        }

        // Subida de archivo (foto cancha)
        MultipartFile file = dto.getFotoCancha();
        if (file != null && !file.isEmpty()) {
            try {
                String ruta = fileStorageService.guardarArchivo(
                        file, "canchas", "cancha_" + dto.getJornada().replaceAll("\\s+", "_"));
                dto.setRutaFotoCancha(ruta);
            } catch (IOException e) {
                e.printStackTrace();
                model.addAttribute("errorArchivo", "❌ Error subiendo la foto de la cancha.");
                return "admin/form-crear-encuentro";
            }
        }

        // Finalmente, creación del match
        try {
            Match creado = matchService.crearEncuentro(dto);
            redirectAttrs.addFlashAttribute("toastMessage", "✅ Encuentro creado con éxito (id: " + creado.getId() + ")");
            redirectAttrs.addFlashAttribute("toastType", "success");
            return "redirect:/web/adminHome/admin/panel";
        } catch (ResponseStatusException ex) {
            model.addAttribute("errorGeneral", "❌ " + ex.getReason());
            return "admin/form-crear-encuentro";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("errorGeneral", "❌ Error inesperado: " + e.getMessage());
            return "admin/form-crear-encuentro";
        }
    }

        @GetMapping("/editar-encuentro")
        public String mostrarFormularioEdicion(Model model) {
            Optional<Match> optional = matchService.verEncuentroSegunCrud();

            if (optional.isEmpty() || optional.get().getEstado() != EstadoEncuentro.ACTUAL) {
                model.addAttribute("error", "❌ No hay encuentro activo para editar.");
                return "redirect:/web/adminHome/admin/panel";
            }

            Match actual = optional.get();
            MatchDTO dto = matchMapper.toDTO(actual); // tu mapper

            // blindaje del DTO para evitar binding nulo en el formulario
            if (dto.getEquipoA() == null) dto.setEquipoA(new MatchDTO.EquiposDTO());
            if (dto.getEquipoB() == null) dto.setEquipoB(new MatchDTO.EquiposDTO());
            if (dto.getGolesEquipoA() == null) dto.setGolesEquipoA(0);
            if (dto.getGolesEquipoB() == null) dto.setGolesEquipoB(0);
            if (dto.getEstado() == null) dto.setEstado(EstadoEncuentro.ACTUAL);

            model.addAttribute("matchDTO", dto);
            return "admin/form-editar-encuentro";
        }


        @PostMapping("/editar-encuentro")
        public String editarEncuentro(@Valid @ModelAttribute MatchDTO matchDTO,
                                      BindingResult result,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {

            System.out.println("🔍 POST /editar-encuentro recibido");

            if (result.hasErrors()) {
                model.addAttribute("errorGeneral", "⚠️ Revisá los campos del formulario.");
                return "admin/form-editar-encuentro";
            }

            // validaciones equipos
            if (matchDTO.getEquipoA() == null || matchDTO.getEquipoA().getNombre() == null
                    || matchDTO.getEquipoA().getNombre().isBlank()) {
                model.addAttribute("errorGeneral", "⚠️ El nombre del Equipo A es obligatorio.");
                return "admin/form-editar-encuentro";
            }
            if (matchDTO.getEquipoB() == null || matchDTO.getEquipoB().getNombre() == null
                    || matchDTO.getEquipoB().getNombre().isBlank()) {
                model.addAttribute("errorGeneral", "⚠️ El nombre del Equipo B es obligatorio.");
                return "admin/form-editar-encuentro";
            }
            if (matchDTO.getEquipoA().getNombre().equalsIgnoreCase(matchDTO.getEquipoB().getNombre())) {
                model.addAttribute("errorGeneral", "⚠️ Equipo A y Equipo B no pueden ser el mismo nombre.");
                return "admin/form-editar-encuentro";
            }

            // defaults
            if (matchDTO.getGolesEquipoA() == null) matchDTO.setGolesEquipoA(0);
            if (matchDTO.getGolesEquipoB() == null) matchDTO.setGolesEquipoB(0);
            if (matchDTO.getEstado() == null) matchDTO.setEstado(EstadoEncuentro.ACTUAL);

            // manejo archivo (si sube)
            MultipartFile file = matchDTO.getFotoCancha();
            if (file != null && !file.isEmpty()) {
                try {
                    String ruta = fileStorageService.guardarArchivo(file, "canchas", "cancha_" + matchDTO.getJornada().replaceAll("\\s+", "_"));
                    matchDTO.setRutaFotoCancha(ruta);
                } catch (IOException e) {
                    e.printStackTrace();
                    model.addAttribute("errorArchivo", "❌ No se pudo subir la imagen.");
                    return "admin/form-editar-encuentro";
                }
            }

            try {
                Optional<Match> optional = matchService.verEncuentroSegunCrud();
                if (optional.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorGeneral", "❌ No hay encuentro actual para editar.");
                    return "redirect:/web/adminHome/admin/panel";
                }

                Match existing = optional.get();
                if (existing.getEstado() != EstadoEncuentro.ACTUAL) {
                    redirectAttributes.addFlashAttribute("errorGeneral", "❌ Solo se puede editar el encuentro ACTUAL.");
                    return "redirect:/web/adminHome/admin/panel";
                }

                // comprobar solapamientos ignorando el propio encuentro
                List<Match> todos = matchService.listarTodosLosEncuentros();
                LocalTime newStart = matchDTO.getHoraInicio();
                LocalTime newEnd = newStart.plusMinutes(matchDTO.getDuracion());
                boolean conflict = todos.stream()
                        .filter(m -> !m.getId().equals(existing.getId()))
                        .filter(m -> m.getFecha() != null && m.getFecha().equals(matchDTO.getFecha()))
                        .anyMatch(m -> {
                            if (m.getHoraInicio() == null) return false;
                            int dur = m.getDuracion() <= 0 ? 60 : m.getDuracion();
                            LocalTime s = m.getHoraInicio();
                            LocalTime e = s.plusMinutes(dur);
                            return newStart.isBefore(e) && s.isBefore(newEnd);
                        });

                if (conflict) {
                    model.addAttribute("errorGeneral", "⚠️ La nueva fecha/hora solapa con otro encuentro.");
                    return "admin/form-editar-encuentro";
                }

                Long id = existing.getId();
                matchService.actualizarEncuentro(id, matchDTO);

                redirectAttributes.addFlashAttribute("toastMessage", "✅ Encuentro actualizado con éxito.");
                redirectAttributes.addFlashAttribute("toastType", "success");

                return "redirect:/web/adminHome/admin/panel";
            } catch (ResponseStatusException rse) {
                model.addAttribute("errorGeneral", "❌ " + rse.getReason());
                return "admin/form-editar-encuentro";
            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("errorGeneral", "❌ Ocurrió un error inesperado: " + e.getMessage());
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
