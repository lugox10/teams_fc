package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.application.service.serviceImpl.NotificacionService;
import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.QrStorageService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.PaymentProofRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.PaymentProofJpaRepository;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("web/adminHome/admin")
public class AdminPanelController {

    private static final Logger log = LoggerFactory.getLogger(AdminPanelController.class);

    private final MatchService matchService;
    private final PaymentProofJpaRepository paymentProofJpaRepository;
    private final FileStorageService fileStorageService;
    private final PlayerService playerService;
    private final ParticipationService participationService;
    private final MatchMapper matchMapper;
    private final PaymentService paymentService;
    private final PaymentProofRepository paymentProofRepository;
    private final QrStorageService qrStorageService;
    private final NotificacionService notificacionService;
    private final ActiveLeagueService activeLeagueService;


    public AdminPanelController(MatchService matchService,
                                FileStorageService fileStorageService,
                                PlayerService playerService,
                                ParticipationService participationService,
                                TeamService teamService,
                                PaymentProofJpaRepository paymentProofJpaRepository,
                                MatchMapper matchMapper,
                                PaymentService paymentService,
                                PaymentProofRepository paymentProofRepository,
                                QrStorageService qrStorageService, NotificacionService notificacionService, ActiveLeagueService activeLeagueService) {
        this.matchService = matchService;
        this.fileStorageService = fileStorageService;
        this.playerService = playerService;
        this.participationService = participationService;
        this.paymentProofJpaRepository = paymentProofJpaRepository;
        this.matchMapper = matchMapper;
        this.paymentService = paymentService;
        this.paymentProofRepository = paymentProofRepository;
        this.qrStorageService = qrStorageService;
        this.notificacionService = notificacionService;
        this.activeLeagueService = activeLeagueService;
    }

    @GetMapping("/panel")
    public String adminDashboard(Model model, @AuthenticationPrincipal UserDetailsImpl userDetails) {
        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();
        String fotoPath = null;

        List<Map<String, Object>> jugadoresConfirmadosView = new ArrayList<>();

        long countTotalRegistrados = 0L;
        long countConfirmadosPorAsistencia = 0L;
        long countConfirmadosPorPago = 0L;
        long countPagoInmediato = 0L;
        long countPagaraDespues = 0L;
        long countPagosMarcados = 0L;
        long countPendienteConfirmacion = 0L;
        long countSinMarcar = 0L;
        int percentConfirmed = 0;
        long totalPlayersApp = 0L;

        if (optionalMatch.isPresent()) {
            Match match = optionalMatch.get();
            model.addAttribute("match", match);

            if (match.getFotoCancha() != null
                    && !match.getFotoCancha().isBlank()
                    && !"null".equalsIgnoreCase(match.getFotoCancha())) {
                String raw = match.getFotoCancha().trim();
                if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("/")) {
                    fotoPath = raw;
                } else {
                    fotoPath = "/uploads/" + raw;
                }
            }

            log.info("Iterando sobre rawConfirmados...");
            List<?> rawConfirmados = matchService.listarConfirmadosDelEncuentroActual();
            if (rawConfirmados == null) rawConfirmados = Collections.emptyList();
            log.info("rawConfirmados size: {}", rawConfirmados.size());

            MatchPaymentDTO paymentDto = null;
            try {
                paymentDto = paymentService.getPaymentStatus(match.getId());
            } catch (Exception e) {
                paymentDto = null;
                log.warn("No se pudo obtener MatchPaymentDTO para match {} : {}", match.getId(), e.getMessage());
            }

            Map<String, MatchPaymentDTO.PlayerPaymentDTO> paymentByUser = new HashMap<>();
            if (paymentDto != null && paymentDto.getJugadores() != null) {
                paymentByUser = paymentDto.getJugadores().stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(
                                p -> Optional.ofNullable(p.getUserName()).orElse("").toLowerCase(),
                                Function.identity(),
                                (a, b) -> a
                        ));
            }

            for (Object r : rawConfirmados) {
                if (r == null) continue;
                String userName = extractString(r, "getUserName", "getUserName", "getUser", "getUsername");
                log.info("Procesando jugador: userName={}", userName);
                String nombreCompleto = extractString(r, "getNombreCompleto", "getNombre", "getName", "getFullName");
                String posicion = extractString(r, "getPosicionDeJuego", "getPosicion", "getPosition");
                String equipo = extractString(r, "getEquipo", "getTeam", "getEquipoNombre", "getTeamName");

                if (userName == null) userName = "";
                String key = userName.toLowerCase();

                MatchPaymentDTO.PlayerPaymentDTO pay = paymentByUser.getOrDefault(key,
                        MatchPaymentDTO.PlayerPaymentDTO.builder()
                                .userName(userName)
                                .nombreCompleto(nombreCompleto)
                                .pagoInmediato(false)
                                .pagaraDespues(false)
                                .confirmadoPorAdmin(false)
                                .build());

                Map<String, Object> row = new HashMap<>();
                row.put("userName", userName);
                row.put("nombreCompleto", nombreCompleto);
                row.put("posicionDeJuego", posicion);
                row.put("equipo", equipo);
                row.put("pagoInmediato", pay.isPagoInmediato());
                row.put("pagaraDespues", pay.isPagaraDespues());
                row.put("confirmadoPorAdmin", pay.isConfirmadoPorAdmin());

                Long playerId = extractPlayerId(r);
                log.info("playerId extraído: {} para userName: {}", playerId, userName);

                if (playerId == null && userName != null && !userName.isBlank()) {
                    try {
                        PlayerDTO pDto = playerService.findByUsername(userName);
                        if (pDto != null) {
                            try {
                                Method idM = pDto.getClass().getMethod("getId");
                                Object idVal = idM.invoke(pDto);
                                if (idVal instanceof Number) playerId = ((Number) idVal).longValue();
                                log.info("Fallback: playerId obtenido por username: {}", playerId);
                            } catch (NoSuchMethodException ignored) {}
                        }
                    } catch (Exception ex) {
                        log.debug("fallback playerService.findByUsername fallo para {}: {}", userName, ex.getMessage());
                    }
                }

                log.info("Consultando comprobante para matchId={}, playerId={}", match.getId(), playerId);
                if (playerId != null) {
                    try {
                        Optional<PaymentProofEntity> proofOpt =
                                paymentProofRepository.findFirstByMatchIdAndPlayerIdAndActiveTrue(match.getId(), playerId);

                        if (proofOpt.isPresent()) {
                            PaymentProofEntity proof = proofOpt.get();
                            String path = proof.getImagePath();
                            if (path != null && !path.startsWith("/") && !path.startsWith("http")) {
                                path = "/uploads/" + path;
                            }
                            row.put("hasPaymentProof", true);
                            row.put("paymentProofPath", path);
                            row.put("paymentProofUploadedAt", proof.getUploadedAt());
                        } else {
                            row.put("hasPaymentProof", false);
                        }
                    } catch (Exception ex) {
                        log.error("Error al consultar comprobante para {} (playerId={})", userName, playerId, ex);
                        row.put("hasPaymentProof", false);
                    }
                } else {
                    row.put("hasPaymentProof", false);
                }

                jugadoresConfirmadosView.add(row);
                log.info("Fila agregada: hasPaymentProof={}, paymentProofPath={}", row.get("hasPaymentProof"), row.get("paymentProofPath"));
            }

            if (jugadoresConfirmadosView.size() > 18) {
                jugadoresConfirmadosView = new ArrayList<>(jugadoresConfirmadosView.subList(0, 18));
            }

            PaymentStatsDTO stats = null;
            try {
                stats = paymentService.getPaymentStats(match.getId());
            } catch (Exception ex) {
                log.warn("No se pudo obtener PaymentStats para match {} : {}", match.getId(), ex.getMessage());
            }

            if (stats != null) {
                countTotalRegistrados = stats.getTotalRegistrados();
                countConfirmadosPorAsistencia = stats.getConfirmadosPorAsistencia();
                countConfirmadosPorPago = stats.getConfirmadosPorPago();
                countPagoInmediato = stats.getPagoInmediato();
                countPagaraDespues = stats.getPagaraDespues();
                countPagosMarcados = stats.getPagosMarcados();
                countPendienteConfirmacion = stats.getPendientesConfirmacion();
                countSinMarcar = stats.getSinMarcar();
            } else {
                countTotalRegistrados = jugadoresConfirmadosView.size();
                countPagoInmediato = jugadoresConfirmadosView.stream().filter(m -> Boolean.TRUE.equals(m.get("pagoInmediato"))).count();
                countPagaraDespues = jugadoresConfirmadosView.stream().filter(m -> Boolean.TRUE.equals(m.get("pagaraDespues"))).count();
                countPendienteConfirmacion = jugadoresConfirmadosView.stream().filter(m -> !Boolean.TRUE.equals(m.get("confirmadoPorAdmin"))).count();
                countPagosMarcados = countPagoInmediato + countPagaraDespues;
                if (paymentDto != null && paymentDto.getJugadores() != null) {
                    countTotalRegistrados = paymentDto.getJugadores().size();
                    countPagoInmediato = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagoInmediato).count();
                    countPagaraDespues = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagaraDespues).count();
                    countConfirmadosPorPago = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isConfirmadoPorAdmin).count();
                    countConfirmadosPorAsistencia = paymentDto.getJugadores().stream()
                            .filter(p -> p.getParticipacion() != null && Boolean.TRUE.equals(p.getParticipacion().isAsistenciaConfirmada()))
                            .count();
                    countSinMarcar = paymentDto.getJugadores().stream()
                            .filter(p -> !p.isPagoInmediato() && !p.isPagaraDespues())
                            .count();
                    countPagosMarcados = countPagoInmediato + countPagaraDespues;
                }
            }

            if (countTotalRegistrados > 0) {
                percentConfirmed = (int) Math.round((countConfirmadosPorAsistencia * 100.0) / countTotalRegistrados);
            } else {
                percentConfirmed = 0;
            }

            try {
                totalPlayersApp = paymentService.countTotalPlayersApp();
            } catch (Exception ex) {
                log.warn("No se pudo contar total players app: {}", ex.getMessage());
                totalPlayersApp = 0L;
            }

            if (paymentDto != null) {
                model.addAttribute("matchPayment", paymentDto);
                model.addAttribute("jugadores", paymentDto.getJugadores());
            }
        } else {
            model.addAttribute("match", null);
        }

        // Después de llenar jugadoresConfirmadosView (la lista de confirmados)
        Set<String> confirmadosUsernames = jugadoresConfirmadosView.stream()
                .map(m -> (String) m.get("userName"))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        model.addAttribute("confirmadosUsernames", confirmadosUsernames);

        model.addAttribute("jugadoresConfirmados", jugadoresConfirmadosView);
        model.addAttribute("countTotalRegistrados", countTotalRegistrados);
        model.addAttribute("countConfirmadosPorAsistencia", countConfirmadosPorAsistencia);
        model.addAttribute("countConfirmadosPorPago", countConfirmadosPorPago);
        model.addAttribute("countPagoInmediato", countPagoInmediato);
        model.addAttribute("countPagaraDespues", countPagaraDespues);
        model.addAttribute("countPagosMarcados", countPagosMarcados);
        model.addAttribute("countPendientesConfirmacion", countPendienteConfirmacion);
        model.addAttribute("countSinMarcar", countSinMarcar);
        model.addAttribute("percentConfirmed", percentConfirmed);
        model.addAttribute("totalPlayersApp", totalPlayersApp);
        model.addAttribute("fotoCanchapath", fotoPath);
        model.addAttribute("cierreDTO", new EncuentroCierreDTO());
        model.addAttribute("jugadoresParaRegistro", matchService.listarConfirmadosDelEncuentroActual());
        model.addAttribute("jugadores", playerService.findAll());
        if (userDetails != null) {
            PlayerDTO admin = playerService.findByUsername(userDetails.getUsername());
            model.addAttribute("usuarioActual", admin);
        }

        log.info("ADMIN PANEL STATS -> totalReg={}, confirmadosAsist={}, confirmadosPago={}, inmediato={}, despues={}, marcados={}, pendientes={}, sinMarcar={}, percent={}, totalApp={}",
                countTotalRegistrados, countConfirmadosPorAsistencia, countConfirmadosPorPago,
                countPagoInmediato, countPagaraDespues, countPagosMarcados, countPendienteConfirmacion,
                countSinMarcar, percentConfirmed, totalPlayersApp);

        String qrGlobalPath = qrStorageService.getGlobalQrPath();
        LocalDateTime qrUpdatedAt = qrStorageService.getGlobalQrUpdatedAt();

        model.addAttribute("qrWebPath", qrGlobalPath);
        model.addAttribute("qrExists", qrGlobalPath != null && !qrGlobalPath.isBlank());
        model.addAttribute("qrUpdatedAt", qrUpdatedAt);

        model.addAttribute("todosJugadores", playerService.findAll());


        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<PlayerDTO> jugadoresDeLaLiga = playerService.findByLeagueId(leagueId);
        model.addAttribute("jugadores", jugadoresDeLaLiga);

        return "admin/adminPanel";
    }

    private String extractString(Object obj, String... getters) {
        if (obj == null) return null;
        for (String g : getters) {
            try {
                Method m = obj.getClass().getMethod(g);
                Object val = m.invoke(obj);
                if (val != null) return String.valueOf(val);
            } catch (NoSuchMethodException ignored) {
            } catch (Exception e) {
                log.debug("extractString: fallo invocando {} en {}: {}", g, obj.getClass().getSimpleName(), e.getMessage());
            }
        }
        return null;
    }

    private Long extractPlayerId(Object r) {
        if (r == null) return null;
        try {
            for (String mName : new String[]{"getJugador", "getPlayer", "getUser", "getUserDto"}) {
                try {
                    Method m = r.getClass().getMethod(mName);
                    Object playerObj = m.invoke(r);
                    if (playerObj == null) continue;
                    try {
                        Method idM = playerObj.getClass().getMethod("getId");
                        Object idVal = idM.invoke(playerObj);
                        if (idVal instanceof Number) return ((Number) idVal).longValue();
                    } catch (NoSuchMethodException ignored) {}
                    if (playerObj instanceof Number) return ((Number) playerObj).longValue();
                } catch (NoSuchMethodException ignored) {}
            }
            for (String idGetter : new String[]{"getJugadorId","getPlayerId","getUserId","getId"}) {
                try {
                    Method m = r.getClass().getMethod(idGetter);
                    Object val = m.invoke(r);
                    if (val instanceof Number) return ((Number) val).longValue();
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception e) {
            log.debug("extractPlayerId fallo: {}", e.getMessage());
        }
        return null;
    }

    @GetMapping("/encuentros")
    public String listarEncuentros(@RequestParam(required = false) String desde,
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

    @GetMapping("/crear-encuentro")
    public String mostrarFormCrear(Model model, RedirectAttributes redirectAttrs) {
        Optional<Match> existente = matchService.verEncuentroSegunCrud();

        if (existente.isPresent() && existente.get().getEstado() == EstadoEncuentro.ACTUAL) {
            redirectAttrs.addFlashAttribute("alertMessage", "⚠️ Ya existe un encuentro ACTUAL. Ciérralo antes de crear otro.");
            redirectAttrs.addFlashAttribute("alertType", "warning");
            redirectAttrs.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        }

        MatchDTO dto = new MatchDTO();
        dto.setEstado(EstadoEncuentro.ACTUAL);
        dto.setGolesEquipoA(0);
        dto.setGolesEquipoB(0);
        dto.setEquipoA(new MatchDTO.EquiposDTO());
        dto.setEquipoB(new MatchDTO.EquiposDTO());

        dto.setNotificarATodos(true);

        List<PlayerDTO> todosJugadores = playerService.findAll(); // Asegúrate de tener PlayerService inyectado
        model.addAttribute("todosJugadores", todosJugadores);

        model.addAttribute("matchDTO", dto);
        return "admin/form-crear-encuentro";
    }

    @PostMapping("/crear-encuentro")
    public String crearEncuentro(@Valid @ModelAttribute("matchDTO") MatchDTO dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttrs) {
        // ---- Validaciones de campos básicos (sin cambios) ----
        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "⚠️ Revisá los campos del formulario.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }

        if (dto.getEquipoA() == null || dto.getEquipoA().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El Equipo A necesita un nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoB() == null || dto.getEquipoB().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El Equipo B necesita un nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoA().getNombre().equalsIgnoreCase(dto.getEquipoB().getNombre())) {
            model.addAttribute("alertMessage", "⚠️ Equipo A y Equipo B no pueden llamarse igual.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }

        if (dto.getFecha() == null || dto.getFecha().isBefore(LocalDate.now())) {
            model.addAttribute("alertMessage", "⚠️ La fecha es obligatoria y no puede ser en el pasado.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }
        if (dto.getHoraInicio() == null) {
            model.addAttribute("alertMessage", "⚠️ La hora de inicio es obligatoria.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }

        if (dto.getGolesEquipoA() == null) dto.setGolesEquipoA(0);
        if (dto.getGolesEquipoB() == null) dto.setGolesEquipoB(0);
        if (dto.getEstado() == null) dto.setEstado(EstadoEncuentro.ACTUAL);
        if (dto.getObservaciones() == null) dto.setObservaciones("");

        // Verificar que no haya otro encuentro ACTUAL
        if (matchService.verEncuentroSegunCrud()
                .filter(m -> m.getEstado() == EstadoEncuentro.ACTUAL)
                .isPresent()) {
            model.addAttribute("alertMessage", "⚠️ Ya hay un encuentro ACTUAL. Ciérralo o cancélalo primero.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }

        // Validación de conflicto de horarios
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
                model.addAttribute("alertMessage", "⚠️ Ese horario se solapa con otro encuentro.");
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                model.addAttribute("todosJugadores", playerService.findAll());
                return "admin/form-crear-encuentro";
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        // ==================== NUEVO: SUBIDA DE FOTO CON LEAGUE ID Y CAPTURA GENERAL ====================
        MultipartFile file = dto.getFotoCancha();
        if (file != null && !file.isEmpty()) {
            try {
                // Obtener leagueId de la liga activa
                Long leagueId = activeLeagueService.getCurrentLeagueId();
                // Usar el nuevo método que incluye leagueId en la ruta
                String ruta = fileStorageService.guardarArchivo(file, leagueId, "canchas",
                        "cancha_" + dto.getJornada().replaceAll("\\s+", "_"));
                dto.setRutaFotoCancha(ruta);
            } catch (Exception e) { // Captura IOException, IllegalArgumentException, etc.
                e.printStackTrace();
                model.addAttribute("alertMessage", "❌ Error subiendo la foto de la cancha: " + e.getMessage());
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                model.addAttribute("todosJugadores", playerService.findAll());
                return "admin/form-crear-encuentro";
            }
        }
        // =====================================================================================

        // Validación de notificaciones
        if (!dto.isNotificarATodos() && (dto.getJugadoresSeleccionados() == null || dto.getJugadoresSeleccionados().isEmpty())) {
            model.addAttribute("alertMessage", "⚠️ Has elegido enviar a jugadores específicos, pero no seleccionaste ninguno.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }

        try {
            Match creado = matchService.crearEncuentro(dto);

            // Envío de notificaciones
            if (dto.isNotificarATodos() || (dto.getJugadoresSeleccionados() != null && !dto.getJugadoresSeleccionados().isEmpty())) {
                List<Long> seleccionados = dto.isNotificarATodos() ? List.of() : dto.getJugadoresSeleccionados();
                notificacionService.enviarInvitacionNuevoEncuentro(creado, dto.isNotificarATodos(), seleccionados);
            }

            redirectAttrs.addFlashAttribute("alertMessage", "✅ Encuentro creado con éxito (id: " + creado.getId() + ")");
            redirectAttrs.addFlashAttribute("alertType", "success");
            redirectAttrs.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        } catch (ResponseStatusException ex) {
            model.addAttribute("alertMessage", "❌ " + ex.getReason());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-crear-encuentro";
        }
    }


    @GetMapping("/editar-encuentro")
    public String mostrarFormularioEdicion(Model model, RedirectAttributes redirectAttributes) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();

        if (optional.isEmpty() || optional.get().getEstado() != EstadoEncuentro.ACTUAL) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ No hay encuentro activo para editar.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        }

        Match actual = optional.get();
        MatchDTO dto = matchMapper.toDTO(actual);
        if (dto.getEquipoA() == null) dto.setEquipoA(new MatchDTO.EquiposDTO());
        if (dto.getEquipoB() == null) dto.setEquipoB(new MatchDTO.EquiposDTO());
        if (dto.getGolesEquipoA() == null) dto.setGolesEquipoA(0);
        if (dto.getGolesEquipoB() == null) dto.setGolesEquipoB(0);
        if (dto.getEstado() == null) dto.setEstado(EstadoEncuentro.ACTUAL);

        dto.setNotificarATodos(true);

        model.addAttribute("matchDTO", dto);
        model.addAttribute("todosJugadores", playerService.findAll()); // Para el selector de notificaciones
        return "admin/form-editar-encuentro";
    }

    @PostMapping("/editar-encuentro")
    public String editarEncuentro(@Valid @ModelAttribute("matchDTO") MatchDTO matchDTO,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {

        // ==================== 1. VERIFICAR ENCUENTRO ACTIVO ====================
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty() || optional.get().getEstado() != EstadoEncuentro.ACTUAL) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Ya no hay un encuentro activo para editar.");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        }
        Match existing = optional.get(); // Guardamos el encuentro activo

        // ==================== 2. VALIDACIONES DEL FORMULARIO ====================
        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "⚠️ Revisá los campos del formulario.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }

        // ==================== 3. VALIDACIONES DE NEGOCIO ====================

        // 3.1 Nombres de equipos
        if (matchDTO.getEquipoA() == null || matchDTO.getEquipoA().getNombre() == null
                || matchDTO.getEquipoA().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El nombre del Equipo A es obligatorio.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getEquipoB() == null || matchDTO.getEquipoB().getNombre() == null
                || matchDTO.getEquipoB().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El nombre del Equipo B es obligatorio.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getEquipoA().getNombre().equalsIgnoreCase(matchDTO.getEquipoB().getNombre())) {
            model.addAttribute("alertMessage", "⚠️ Equipo A y Equipo B no pueden ser el mismo nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }

        // 3.2 Fecha y hora
        if (matchDTO.getFecha() == null || matchDTO.getFecha().isBefore(LocalDate.now())) {
            model.addAttribute("alertMessage", "⚠️ La fecha no puede ser en el pasado.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getHoraInicio() == null) {
            model.addAttribute("alertMessage", "⚠️ La hora de inicio es obligatoria.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }

        // 3.3 Notificaciones: si se elige enviar a jugadores específicos, debe haber al menos uno seleccionado
        if (!matchDTO.isNotificarATodos() && (matchDTO.getJugadoresSeleccionados() == null || matchDTO.getJugadoresSeleccionados().isEmpty())) {
            model.addAttribute("alertMessage", "⚠️ Has elegido enviar a jugadores específicos, pero no seleccionaste ninguno.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }

        // 3.4 Valores por defecto
        if (matchDTO.getGolesEquipoA() == null) matchDTO.setGolesEquipoA(0);
        if (matchDTO.getGolesEquipoB() == null) matchDTO.setGolesEquipoB(0);
        if (matchDTO.getEstado() == null) matchDTO.setEstado(EstadoEncuentro.ACTUAL);

        // ==================== 4. SUBIDA DE FOTO (OPCIONAL) ====================
        MultipartFile file = matchDTO.getFotoCancha();
        if (file != null && !file.isEmpty()) {
            try {
                Long leagueId = activeLeagueService.getCurrentLeagueId();
                String ruta = fileStorageService.guardarArchivo(file, leagueId, "canchas",
                        "cancha_" + matchDTO.getJornada().replaceAll("\\s+", "_"));
                matchDTO.setRutaFotoCancha(ruta);
            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("alertMessage", "❌ No se pudo subir la imagen: " + e.getMessage());
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                model.addAttribute("todosJugadores", playerService.findAll());
                return "admin/form-editar-encuentro";
            }
        }

        // ==================== 5. VALIDACIÓN DE SOLAPAMIENTO DE HORARIOS ====================
        List<Match> todos = matchService.listarTodosLosEncuentros();
        LocalTime newStart = matchDTO.getHoraInicio();
        LocalTime newEnd = newStart.plusMinutes(matchDTO.getDuracion() <= 0 ? 60 : matchDTO.getDuracion());
        boolean conflict = todos.stream()
                .filter(m -> !m.getId().equals(existing.getId())) // Excluir el encuentro actual
                .filter(m -> m.getFecha() != null && m.getFecha().equals(matchDTO.getFecha()))
                .anyMatch(m -> {
                    if (m.getHoraInicio() == null) return false;
                    int dur = m.getDuracion() <= 0 ? 60 : m.getDuracion();
                    LocalTime s = m.getHoraInicio();
                    LocalTime e = s.plusMinutes(dur);
                    return newStart.isBefore(e) && s.isBefore(newEnd);
                });

        if (conflict) {
            model.addAttribute("alertMessage", "⚠️ La nueva fecha/hora solapa con otro encuentro.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }

        // ==================== 6. ACTUALIZAR OBSERVACIONES DE EQUIPOS ====================
        if (matchDTO.getEquipoA() != null && existing.getEquipoA() != null) {
            existing.getEquipoA().setObservacionesTeam(matchDTO.getEquipoA().getObservacionesTeam());
        }
        if (matchDTO.getEquipoB() != null && existing.getEquipoB() != null) {
            existing.getEquipoB().setObservacionesTeam(matchDTO.getEquipoB().getObservacionesTeam());
        }

        // ==================== 7. GUARDAR CAMBIOS ====================
        try {
            Match actualizado = matchService.actualizarEncuentro(existing.getId(), matchDTO);

            // ==================== 8. ENVÍO DE NOTIFICACIONES ====================
            if (matchDTO.isNotificarATodos() || (matchDTO.getJugadoresSeleccionados() != null && !matchDTO.getJugadoresSeleccionados().isEmpty())) {
                List<Long> seleccionados = matchDTO.isNotificarATodos() ? List.of() : matchDTO.getJugadoresSeleccionados();
                notificacionService.enviarInvitacionNuevoEncuentro(actualizado, matchDTO.isNotificarATodos(), seleccionados);
            }

            redirectAttributes.addFlashAttribute("alertMessage", "✅ Encuentro actualizado con éxito.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";

        } catch (ResponseStatusException rse) {
            model.addAttribute("alertMessage", "❌ " + rse.getReason());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage", "❌ Ocurrió un error inesperado: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findAll());
            return "admin/form-editar-encuentro";
        }
    }

    @PostMapping("/procesar-estadisticas")
    public String procesarEstadisticas(
            @ModelAttribute EncuentroCierreDTO cierreDTO,
            @RequestParam String accion,
            RedirectAttributes redirectAttributes) {
        try {
            if ("cerrar".equals(accion)) {
                matchService.cerrarYRegistrarEstadisticas(cierreDTO.getEncuentroId(), cierreDTO);
                redirectAttributes.addFlashAttribute("alertMessage", "🏁 Encuentro cerrado con éxito");
                redirectAttributes.addFlashAttribute("alertType", "success");
                redirectAttributes.addFlashAttribute("showToast", true);
            } else {
                matchService.guardarEstadisticasDelEncuentro(cierreDTO.getEncuentroId(), cierreDTO);
                redirectAttributes.addFlashAttribute("alertMessage", "✅ Estadísticas guardadas");
                redirectAttributes.addFlashAttribute("alertType", "success");
                redirectAttributes.addFlashAttribute("showToast", true);
                redirectAttributes.addFlashAttribute("reabrirModalEstadisticas", true);
            }
        } catch (ResponseStatusException e) {
            log.warn("Error controlado al procesar estadísticas: {}", e.getReason());
            redirectAttributes.addFlashAttribute("alertMessage", "❌ " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            redirectAttributes.addFlashAttribute("reabrirModalEstadisticas", true);
        } catch (Exception e) {
            log.error("Error inesperado al procesar estadísticas", e);
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error inesperado del sistema");
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            redirectAttributes.addFlashAttribute("reabrirModalEstadisticas", true);
        }
        return "redirect:/web/adminHome/admin/panel";
    }

    @GetMapping("/public/encuentros/entre-fechas")
    public String verEncuentrosEntreFechas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            LocalDate hasta,
            Model model) {
        if (desde != null && hasta != null) {
            List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechas(desde, hasta);
            model.addAttribute("encuentros", encuentros);
        }
        return "public/encuentros/busqueda-entre-fechas";
    }

    @GetMapping("/public/encuentro/detalle/{id}")
    public String verDetalleHistorico(@PathVariable Long id,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        try {
            MatchDetalleDTO detalle = matchService.obtenerDetalleDelEncuentro(id);

            model.addAttribute("detalle", detalle);
            model.addAttribute("totalGoles", detalle.getJugadores().stream().mapToInt(ParticipationPlayerDTO::getGolesMarcados).sum());
            model.addAttribute("totalAsistencias", detalle.getJugadores().stream().mapToInt(ParticipationPlayerDTO::getAsistencias).sum());

            detalle.getJugadores().stream()
                    .max((a, b) -> Integer.compare(a.getGolesMarcados(), b.getGolesMarcados()))
                    .ifPresent(j -> model.addAttribute("maxGoleador", j));

            detalle.getJugadores().stream()
                    .max((a, b) -> Integer.compare(a.getAsistencias(), b.getAsistencias()))
                    .ifPresent(j -> model.addAttribute("maxAsistidor", j));

            return "public/encuentros/detalle-historico";
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/encuentros";
        }
    }

    @GetMapping("/detalle/{id}")
    public String detalleEncuentro(@PathVariable Long id,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("detalle", matchService.obtenerDetalleDelEncuentro(id));
            return "admin/detalle-encuentro";
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        }
    }

    @GetMapping("/jugadores")
    public String listarJugadores(@RequestParam(required = false) String query, Model model) {
        Long leagueId = activeLeagueService.getCurrentLeagueId(); // obtener liga activa
        List<PlayerDTO> jugadores;
        if (query == null || query.isBlank()) {
            jugadores = playerService.findAll(); // ya filtrado por liga
        } else {
            jugadores = playerService.searchByUsernameOrNameOrLastName(query, leagueId); // nuevo método
        }
        model.addAttribute("jugadores", jugadores);
        return "admin/jugadores";
    }


}