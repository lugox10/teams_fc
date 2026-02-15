package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;


import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.TeamService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.QrStorageService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.PlayerDTO;
import com.lugo.teams_fc.application.dto.PaymentStatsDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.domain.model.PaymentProofEntity;
import com.lugo.teams_fc.domain.repositories.PaymentProofRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.PaymentProofJpaRepository;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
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


    public AdminPanelController(MatchService matchService,
                                FileStorageService fileStorageService,
                                PlayerService playerService,
                                ParticipationService participationService,
                                TeamService teamService, PaymentProofJpaRepository paymentProofJpaRepository,
                                MatchMapper matchMapper,
                                PaymentService paymentService,
                                PaymentProofRepository paymentProofRepository, QrStorageService qrStorageService) {
        this.matchService = matchService;
        this.fileStorageService = fileStorageService;
        this.playerService = playerService;
        this.participationService = participationService;
        this.paymentProofJpaRepository = paymentProofJpaRepository;
        this.matchMapper = matchMapper;
        this.paymentService = paymentService;
        this.paymentProofRepository = paymentProofRepository;
        this.qrStorageService = qrStorageService;
    }


    @GetMapping("/panel")
    public String adminDashboard(Model model, @AuthenticationPrincipal UserDetailsImpl userDetails) {
        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();
        String fotoPath = null;

        // Lista "view" que vamos a pasar al Thymeleaf
        List<Map<String, Object>> jugadoresConfirmadosView = new ArrayList<>();

        // Valores que la plantilla espera (nombres exactos)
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
            // ---------- Normalizar ruta QR para la vista (Asegura leading slash y /uploads/) ----------
            // ---------- Normalizar ruta QR para la vista ----------



            model.addAttribute("match", match);


            // Construir fotoCanchapath (robusto)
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
            // 1) obtener lista de confirmados (puede ser DTO propio con posicion/equipo)
            List<?> rawConfirmados = matchService.listarConfirmadosDelEncuentroActual();
            if (rawConfirmados == null) rawConfirmados = Collections.emptyList();
            log.info("rawConfirmados size: {}", rawConfirmados.size());
            if (!rawConfirmados.isEmpty()) {
                log.info("Tipo del primer elemento: {}", rawConfirmados.get(0).getClass().getName());
            }
            // 2) obtener estado de pagos desde PaymentService (dto simple)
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

            // 3) fusionar: por cada elemento de rawConfirmados extraigo username, nombre, posicion, equipo
            for (Object r : rawConfirmados) {
                if (r == null) continue;
                String userName = extractString(r, "getUserName", "getUserName", "getUser", "getUsername");
                log.info("Procesando jugador: userName={}", userName);
                String nombreCompleto = extractString(r, "getNombreCompleto", "getNombre", "getName", "getFullName");
                String posicion = extractString(r, "getPosicionDeJuego", "getPosicion", "getPosition");
                String equipo = extractString(r, "getEquipo", "getTeam", "getEquipoNombre", "getTeamName");

                if (userName == null) userName = ""; // evitar NPEs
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

                // --- NUEVO: consultar comprobante activo usando paymentProofRepository ---
                Long playerId = extractPlayerId(r);
                log.info("playerId extraído: {} para userName: {}", playerId, userName);

                // fallback: intentar buscar id por username vía playerService si extractPlayerId falla
                if (playerId == null && userName != null && !userName.isBlank()) {
                    try {
                        PlayerDTO pDto = playerService.findByUsername(userName);
                        if (pDto != null) {
                            try {
                                Method idM = pDto.getClass().getMethod("getId");
                                Object idVal = idM.invoke(pDto);
                                if (idVal instanceof Number) playerId = ((Number) idVal).longValue();
                                log.info("Fallback: playerId obtenido por username: {}", playerId);
                            } catch (NoSuchMethodException ignored) {
                                // si no tiene getId(), no hacemos nada
                            }
                        }
                    } catch (Exception ex) {
                        log.debug("fallback playerService.findByUsername fallo para {}: {}", userName, ex.getMessage());
                    }
                }

                log.info("Consultando comprobante para matchId={}, playerId={}", match.getId(), playerId);
                if (playerId != null) {
                    try {
                        // Usa el método derivado correcto del repo (findFirstBy...)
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

            // LIMITAR A 18 (si es necesario)
            if (jugadoresConfirmadosView.size() > 18) {
                jugadoresConfirmadosView = new ArrayList<>(jugadoresConfirmadosView.subList(0, 18));
            }

            // --- Ahora: usar PaymentStatsDTO como fuente de verdad para las cards ---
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
                // fallback razonable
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

            // Exponer DTO y lista de jugadores original si la vista los necesita
            if (paymentDto != null) {
                model.addAttribute("matchPayment", paymentDto);
                model.addAttribute("jugadores", paymentDto.getJugadores());
            }
        } else {
            model.addAttribute("match", null);
        }

        // PASAR AL MODEL (nombres esperados por la vista)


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


        // Qr global
        String qrGlobalPath = qrStorageService.getGlobalQrPath();
        LocalDateTime qrUpdatedAt = qrStorageService.getGlobalQrUpdatedAt();

        model.addAttribute("qrWebPath", qrGlobalPath);
        model.addAttribute("qrExists", qrGlobalPath != null && !qrGlobalPath.isBlank());
        model.addAttribute("qrUpdatedAt", qrUpdatedAt);



        return "admin/adminPanel";
    }


    /**
     * Helper reflection: intenta invocar varios getters y devuelve el valor como String (primer no-nulo).
     */
    private String extractString(Object obj, String... getters) {
        if (obj == null) return null;
        for (String g : getters) {
            try {
                Method m = obj.getClass().getMethod(g);
                Object val = m.invoke(obj);
                if (val != null) return String.valueOf(val);
            } catch (NoSuchMethodException ignored) {
                // siguiente getter candidato
            } catch (Exception e) {
                log.debug("extractString: fallo invocando {} en {}: {}", g, obj.getClass().getSimpleName(), e.getMessage());
            }
        }
        return null;
    }

    /**
     * Extrae playerId de un objeto (varias formas): busca getters convencionales,
     * intenta extraer un objeto jugador y su getId(), o getters directos de id.
     */
    private Long extractPlayerId(Object r) {
        if (r == null) return null;
        try {
            // 1) intentar obtener un sub-objeto jugador y luego su id
            for (String mName : new String[]{"getJugador", "getPlayer", "getUser", "getUserDto"}) {
                try {
                    Method m = r.getClass().getMethod(mName);
                    Object playerObj = m.invoke(r);
                    if (playerObj == null) continue;
                    // si el objeto tiene getId()
                    try {
                        Method idM = playerObj.getClass().getMethod("getId");
                        Object idVal = idM.invoke(playerObj);
                        if (idVal instanceof Number) return ((Number) idVal).longValue();
                    } catch (NoSuchMethodException ignored) {}
                    if (playerObj instanceof Number) return ((Number) playerObj).longValue();
                } catch (NoSuchMethodException ignored) {}
            }

            // 2) intentos directos que retornen id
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

    // ---------------------------------------------------------------------
    // Resto de endpoints (crear/editar/estadísticas) los mantengo como estaban
    // (si necesitas los métodos POST/GET exactos pégalos aquí desde tu controlador original).
    // ---------------------------------------------------------------------




/* ------------------------------------------------------------------
   SUGERENCIA: PaymentProofRepository mínimo (añádelo en tu package de repositorios)
   ------------------------------------------------------------------ */

// public interface PaymentProofRepository extends JpaRepository<PaymentProofEntity, Long> {
//     // adaptarlo a los nombres de campos de tu entidad
//     Optional<PaymentProofEntity> findFirstByMatchIdAndPlayerIdAndActiveTrue(Long matchId, Long playerId);
//     // wrapper si prefieres el nombre usado en el controller
//     default Optional<PaymentProofEntity> findActiveByMatchAndPlayer(Long matchId, Long playerId) {
//         return findFirstByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);
//     }
// }

    /**
         * Helper reflection: intenta invocar varios getters y devuelve el valor como String (primer no-nulo).
         */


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
        if (dto.getObservaciones() == null) dto.setObservaciones("");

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
                String ruta = fileStorageService.guardarArchivo(
                        file,
                        "canchas",
                        "cancha_" + matchDTO.getJornada().replaceAll("\\s+", "_")
                );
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
            Match match = optional.get();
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

            // 🔥 Actualizar también observacionesTeam de equipos
            if (matchDTO.getEquipoA() != null && existing.getEquipoA() != null) {
                existing.getEquipoA().setObservacionesTeam(matchDTO.getEquipoA().getObservacionesTeam());
            }
            if (matchDTO.getEquipoB() != null && existing.getEquipoB() != null) {
                existing.getEquipoB().setObservacionesTeam(matchDTO.getEquipoB().getObservacionesTeam());
            }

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
        if ("cerrar".equals(accion)) {
            matchService.cerrarYRegistrarEstadisticas(
                    cierreDTO.getEncuentroId(), cierreDTO
            );
            redirectAttributes.addFlashAttribute(
                    "toastMessage", "🏁 Encuentro cerrado..."
            );
            return "redirect:/web/adminHome/admin/panel";
        }

        // GUARDADO PARCIAL
        matchService.guardarEstadisticasDelEncuentro(
                cierreDTO.getEncuentroId(), cierreDTO
        );

        redirectAttributes.addFlashAttribute(
                "toastMessage", "✅ Estadísticas guardadas"
        );
        redirectAttributes.addFlashAttribute(
                "reabrirModalEstadisticas", true
        );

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

}
