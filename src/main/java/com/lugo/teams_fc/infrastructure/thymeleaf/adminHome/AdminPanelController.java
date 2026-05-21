package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
import com.lugo.teams_fc.application.dto.leagueDTO.LeagueDTO;
import com.lugo.teams_fc.application.dto.leagueDTO.UserLeagueDTO;
import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.service.serviceImpl.NotificacionService;
import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.services.*;
import com.lugo.teams_fc.application.service.storage.FileStorageService;
import com.lugo.teams_fc.application.service.storage.PaymentService;
import com.lugo.teams_fc.application.service.storage.QrStorageService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.PaymentProofRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.PaymentProofJpaRepository;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import net.coobird.thumbnailator.Thumbnails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Controller
@RequestMapping("web/adminHome/admin")
public class AdminPanelController {

    private static final Logger log = LoggerFactory.getLogger(AdminPanelController.class);

    @Value("${reservs.base.url:http://localhost:8081/teams-reservs}")
    private String reservsBaseUrl;

    @ModelAttribute("reservsBaseUrl")
    public String getReservsBaseUrl() {
        return reservsBaseUrl;
    }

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
    private final LeagueService leagueService;

    public AdminPanelController(MatchService matchService,
                                FileStorageService fileStorageService,
                                PlayerService playerService,
                                ParticipationService participationService,
                                TeamService teamService,
                                PaymentProofJpaRepository paymentProofJpaRepository,
                                MatchMapper matchMapper,
                                PaymentService paymentService,
                                PaymentProofRepository paymentProofRepository,
                                QrStorageService qrStorageService,
                                NotificacionService notificacionService,
                                ActiveLeagueService activeLeagueService,
                                LeagueService leagueService) {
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
        this.leagueService = leagueService;
    }

    // ==================== MÉTODO PRINCIPAL ====================
    @GetMapping("/panel")
    public String adminDashboard(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 @RequestParam(required = false, defaultValue = "partido") String tab,
                                 Model model,
                                 @AuthenticationPrincipal UserDetailsImpl userDetails) {

        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();
        String fotoPath = null;
        List<Map<String, Object>> jugadoresConfirmadosView = new ArrayList<>();
        long totalPlayersApp = 0L;
        ResultadosEstadisticas resultados = new ResultadosEstadisticas();
        Set<String> confirmadosUsernames = new HashSet<>();

        if (optionalMatch.isPresent()) {
            Match match = optionalMatch.get();
            model.addAttribute("match", match);
            model.addAttribute("maxPlayersPerTeam", match.getMatchFormat().getPlayersPerTeam());

            fotoPath = procesarFotoMatch(match);
            model.addAttribute("fotoCanchapath", fotoPath);

            List<?> rawConfirmados = matchService.listarConfirmadosDelEncuentroActual();
            if (rawConfirmados == null) rawConfirmados = Collections.emptyList();

            MatchPaymentDTO paymentDto = obtenerPaymentDto(match.getId());
            Map<String, MatchPaymentDTO.PlayerPaymentDTO> paymentByUser = construirMapaPagosPorUsuario(paymentDto);

            jugadoresConfirmadosView = construirJugadoresConfirmados(rawConfirmados, paymentByUser, match.getId());

            int maxJugadoresPartido = match.getMatchFormat().getPlayersPerTeam() * 2;
            if (jugadoresConfirmadosView.size() > maxJugadoresPartido) {
                jugadoresConfirmadosView = new ArrayList<>(jugadoresConfirmadosView.subList(0, maxJugadoresPartido));
            }

            PaymentStatsDTO stats = obtenerPaymentStats(match.getId());
            resultados = calcularEstadisticas(stats, jugadoresConfirmadosView, paymentDto);

            totalPlayersApp = obtenerTotalPlayersApp();

            confirmadosUsernames = jugadoresConfirmadosView.stream()
                    .map(m -> (String) m.get("userName"))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            model.addAttribute("confirmadosUsernames", confirmadosUsernames);
            model.addAttribute("jugadoresConfirmados", jugadoresConfirmadosView);
            model.addAttribute("cierreDTO", new EncuentroCierreDTO());
            model.addAttribute("jugadoresParaRegistro", matchService.listarConfirmadosDelEncuentroActual());

            if (paymentDto != null) {
                model.addAttribute("matchPayment", paymentDto);
                model.addAttribute("jugadoresPago", paymentDto.getJugadores());
            }
        } else {
            model.addAttribute("match", null);
            model.addAttribute("maxPlayersPerTeam", 11);
            model.addAttribute("confirmadosUsernames", confirmadosUsernames);
            model.addAttribute("jugadoresConfirmados", jugadoresConfirmadosView);
        }

        agregarDatosComunes(model, userDetails, resultados, totalPlayersApp);
        cargarInfoPartidosDelMes(model);

        log.info("ADMIN PANEL STATS -> totalReg={}, confirmadosAsist={}, confirmadosPago={}, inmediato={}, despues={}, marcados={}, pendientes={}, sinMarcar={}, percent={}, totalApp={}",
                resultados.countTotalRegistrados,
                resultados.countConfirmadosPorAsistencia,
                resultados.countConfirmadosPorPago,
                resultados.countPagoInmediato,
                resultados.countPagaraDespues,
                resultados.countPagosMarcados,
                resultados.countPendienteConfirmacion,
                resultados.countSinMarcar,
                resultados.percentConfirmed,
                totalPlayersApp);

        Long leagueId = activeLeagueService.getCurrentLeagueId();
        Pageable pageable = PageRequest.of(page, size);
        Page<PlayerDTO> playersPage = playerService.findPageByLeagueId(leagueId, pageable);

        model.addAttribute("jugadoresPaginados", playersPage.getContent());
        model.addAttribute("currentPage", playersPage.getNumber());
        model.addAttribute("totalPages", playersPage.getTotalPages());
        model.addAttribute("size", playersPage.getSize());
        model.addAttribute("activeTab", tab);

        // Obtener deudas pendientes de la liga
        List<ParticipationPlayer> deudasPendientesAdmin = participationService.findDeudasPendientesByLeague(leagueId);
        model.addAttribute("deudasPendientesAdmin", deudasPendientesAdmin);

        return "admin/adminPanel";
    }
    // ==================== MÉTODOS PRIVADOS AUXILIARES ====================
    private void cargarMiembrosPaginados(int page, int size, Model model) {
        Long leagueId = activeLeagueService.getCurrentLeagueId();

        // Ordenar por fecha de ingreso (joinedAt) descendente, por ejemplo
        Sort sort = Sort.by("joinedAt").descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<UserLeagueDTO> membersPage = leagueService.getLeagueMembers(leagueId, pageable);

        // Atributos comunes para ambas vistas
        model.addAttribute("members", membersPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", membersPage.getTotalPages());
        model.addAttribute("size", size);
        model.addAttribute("totalItems", membersPage.getTotalElements());
        model.addAttribute("liga", leagueService.getLeagueById(leagueId));
    }

    private String procesarFotoMatch(Match match) {
        if (match.getFotoCancha() != null && !match.getFotoCancha().isBlank() && !"null".equalsIgnoreCase(match.getFotoCancha())) {
            String raw = match.getFotoCancha().trim();
            if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("/")) {
                return raw;
            } else {
                return "/uploads/" + raw;
            }
        }
        return null;
    }

    private MatchPaymentDTO obtenerPaymentDto(Long matchId) {
        try {
            return paymentService.getPaymentStatus(matchId);
        } catch (Exception e) {
            log.warn("No se pudo obtener MatchPaymentDTO para match {} : {}", matchId, e.getMessage());
            return null;
        }
    }

    private Map<String, MatchPaymentDTO.PlayerPaymentDTO> construirMapaPagosPorUsuario(MatchPaymentDTO paymentDto) {
        if (paymentDto != null && paymentDto.getJugadores() != null) {
            return paymentDto.getJugadores().stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(
                            p -> Optional.ofNullable(p.getUserName()).orElse("").toLowerCase(),
                            Function.identity(),
                            (a, b) -> a
                    ));
        }
        return Collections.emptyMap();
    }

    private List<Map<String, Object>> construirJugadoresConfirmados(
            List<?> rawConfirmados,
            Map<String, MatchPaymentDTO.PlayerPaymentDTO> paymentByUser,
            Long matchId) {

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object r : rawConfirmados) {
            if (r == null) continue;
            String userName = extractString(r, "getUserName", "getUserName", "getUser", "getUsername");
            String key = userName != null ? userName.toLowerCase() : "";
            MatchPaymentDTO.PlayerPaymentDTO pay = paymentByUser.getOrDefault(key,
                    MatchPaymentDTO.PlayerPaymentDTO.builder()
                            .userName(userName)
                            .pagoInmediato(false)
                            .pagaraDespues(false)
                            .confirmadoPorAdmin(false)
                            .build());
            Map<String, Object> row = construirFilaJugador(r, pay, matchId);
            lista.add(row);
        }
        return lista;
    }

    private Map<String, Object> construirFilaJugador(Object raw, MatchPaymentDTO.PlayerPaymentDTO pay, Long matchId) {
        String userName = extractString(raw, "getUserName", "getUserName", "getUser", "getUsername");
        String nombreCompleto = extractString(raw, "getNombreCompleto", "getNombre", "getName", "getFullName");
        String posicion = extractString(raw, "getPosicionDeJuego", "getPosicion", "getPosition");
        String equipo = extractString(raw, "getEquipo", "getTeam", "getEquipoNombre", "getTeamName");

        if (userName == null) userName = "";

        Map<String, Object> row = new HashMap<>();
        row.put("userName", userName);
        row.put("nombreCompleto", nombreCompleto);
        row.put("posicionDeJuego", posicion);
        row.put("equipo", equipo);
        row.put("pagoInmediato", pay != null ? pay.isPagoInmediato() : false);
        row.put("pagaraDespues", pay != null ? pay.isPagaraDespues() : false);
        row.put("confirmadoPorAdmin", pay != null ? pay.isConfirmadoPorAdmin() : false);

        Long playerId = extractPlayerId(raw);
        log.info("playerId extraído: {} para userName: {}", playerId, userName);

        if (playerId == null && userName != null && !userName.isBlank()) {
            playerId = obtenerPlayerIdPorUsername(userName);
        }

        if (playerId != null) {
            procesarComprobante(row, matchId, playerId, userName);
        } else {
            // Intentar igual con userName aunque playerId sea null
            procesarComprobante(row, matchId, null, userName);
        }

        return row;
    }

    private Long obtenerPlayerIdPorUsername(String userName) {
        if (userName == null || userName.isBlank()) return null;
        try {
            PlayerDTO pDto = playerService.findByUsername(userName);
            if (pDto != null) {
                log.info("✅ PlayerDTO encontrado para {} con ID: {}", userName, pDto.getId());
                return pDto.getId();
            } else {
                log.warn("⚠️ No se encontró PlayerDTO para username: {}", userName);
            }
        } catch (Exception ex) {
            log.error("❌ Error en obtenerPlayerIdPorUsername para {}: {}", userName, ex.getMessage());
        }
        return null;
    }

    private void procesarComprobante(Map<String, Object> row, Long matchId, Long playerId, String userName) {
        try {
            Optional<PaymentProofEntity> proofOpt = Optional.empty();
            if (playerId != null) {
                proofOpt = paymentProofRepository.findFirstByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);
            }
            if (proofOpt.isEmpty() && playerId != null) {
                proofOpt = paymentProofRepository.findFirstByPlayerIdAndActiveTrue(playerId);
            }
            if (proofOpt.isEmpty() && userName != null && !userName.isBlank()) {
                Long idPorUsername = obtenerPlayerIdPorUsername(userName);
                if (idPorUsername != null) {
                    proofOpt = paymentProofRepository.findFirstByPlayerIdAndActiveTrue(idPorUsername);
                }
            }

            if (proofOpt.isPresent()) {
                PaymentProofEntity proof = proofOpt.get();
                String rawPath = proof.getImagePath();

                // 🔥 Construir ruta pública ABSOLUTA (la que usará el <img>)
                String publicPath = rawPath != null ? ("/uploads/" + rawPath) : null;
                // Evitar duplicación si rawPath ya empezaba con /uploads/
                if (publicPath != null && publicPath.startsWith("/uploads//uploads/")) {
                    publicPath = publicPath.replace("/uploads//uploads/", "/uploads/");
                }

                row.put("hasPaymentProof", true);
                row.put("paymentProofPath", publicPath);
                row.put("paymentProofUploadedAt", proof.getUploadedAt());
                row.put("proofId", proof.getId());
                row.put("proofMatchId", proof.getMatchId());
                log.info("✅ Ruta pública para {}: {}", userName, publicPath);
            } else {
                row.put("hasPaymentProof", false);
            }
        } catch (Exception ex) {
            log.error("Error en procesarComprobante: {}", ex.getMessage(), ex);
            row.put("hasPaymentProof", false);
        }
    }

    private PaymentStatsDTO obtenerPaymentStats(Long matchId) {
        try {
            return paymentService.getPaymentStats(matchId);
        } catch (Exception ex) {
            log.warn("No se pudo obtener PaymentStats para match {} : {}", matchId, ex.getMessage());
            return null;
        }
    }

    private ResultadosEstadisticas calcularEstadisticas(
            PaymentStatsDTO stats,
            List<Map<String, Object>> jugadoresConfirmadosView,
            MatchPaymentDTO paymentDto) {

        ResultadosEstadisticas res = new ResultadosEstadisticas();

        if (stats != null) {
            res.countTotalRegistrados = stats.getTotalRegistrados();
            res.countConfirmadosPorAsistencia = stats.getConfirmadosPorAsistencia();
            res.countConfirmadosPorPago = stats.getConfirmadosPorPago();
            res.countPagoInmediato = stats.getPagoInmediato();
            res.countPagaraDespues = stats.getPagaraDespues();
            res.countPagosMarcados = stats.getPagosMarcados();
            res.countPendienteConfirmacion = stats.getPendientesConfirmacion();
            res.countSinMarcar = stats.getSinMarcar();
        } else {
            res.countTotalRegistrados = jugadoresConfirmadosView.size();
            res.countPagoInmediato = jugadoresConfirmadosView.stream().filter(m -> Boolean.TRUE.equals(m.get("pagoInmediato"))).count();
            res.countPagaraDespues = jugadoresConfirmadosView.stream().filter(m -> Boolean.TRUE.equals(m.get("pagaraDespues"))).count();
            res.countPendienteConfirmacion = jugadoresConfirmadosView.stream().filter(m -> !Boolean.TRUE.equals(m.get("confirmadoPorAdmin"))).count();
            res.countPagosMarcados = res.countPagoInmediato + res.countPagaraDespues;

            if (paymentDto != null && paymentDto.getJugadores() != null) {
                res.countTotalRegistrados = paymentDto.getJugadores().size();
                res.countPagoInmediato = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagoInmediato).count();
                res.countPagaraDespues = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagaraDespues).count();
                res.countConfirmadosPorPago = paymentDto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isConfirmadoPorAdmin).count();
                res.countConfirmadosPorAsistencia = paymentDto.getJugadores().stream()
                        .filter(p -> p.getParticipacion() != null && Boolean.TRUE.equals(p.getParticipacion().isAsistenciaConfirmada()))
                        .count();
                res.countSinMarcar = paymentDto.getJugadores().stream()
                        .filter(p -> !p.isPagoInmediato() && !p.isPagaraDespues())
                        .count();
                res.countPagosMarcados = res.countPagoInmediato + res.countPagaraDespues;
            }
        }

        if (res.countTotalRegistrados > 0) {
            res.percentConfirmed = (int) Math.round((res.countConfirmadosPorAsistencia * 100.0) / res.countTotalRegistrados);
        } else {
            res.percentConfirmed = 0;
        }

        return res;
    }

    private long obtenerTotalPlayersApp() {
        try {
            return paymentService.countTotalPlayersApp();
        } catch (Exception ex) {
            log.warn("No se pudo contar total players app: {}", ex.getMessage());
            return 0L;
        }
    }

    private void agregarDatosComunes(Model model, UserDetailsImpl userDetails, ResultadosEstadisticas resultados, long totalPlayersApp) {
        model.addAttribute("countTotalRegistrados", resultados.countTotalRegistrados);
        model.addAttribute("countConfirmadosPorAsistencia", resultados.countConfirmadosPorAsistencia);
        model.addAttribute("countConfirmadosPorPago", resultados.countConfirmadosPorPago);
        model.addAttribute("countPagoInmediato", resultados.countPagoInmediato);
        model.addAttribute("countPagaraDespues", resultados.countPagaraDespues);
        model.addAttribute("countPagosMarcados", resultados.countPagosMarcados);
        model.addAttribute("countPendientesConfirmacion", resultados.countPendienteConfirmacion);
        model.addAttribute("countSinMarcar", resultados.countSinMarcar);
        model.addAttribute("percentConfirmed", resultados.percentConfirmed);
        model.addAttribute("totalPlayersApp", totalPlayersApp);

        // ---------- QR por liga (reemplaza el global) ----------
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (leagueId != null) {
            String qrPath = qrStorageService.getQrPathForLeague(leagueId);
            LocalDateTime qrUpdatedAt = qrStorageService.getQrUpdatedAtForLeague(leagueId);
            model.addAttribute("qrWebPath", qrPath);
            model.addAttribute("qrExists", qrPath != null && !qrPath.isBlank());
            model.addAttribute("qrUpdatedAt", qrUpdatedAt);
            log.debug("QR para liga {}: {}", leagueId, qrPath);
        } else {
            // Usuario sin liga: no mostrar QR
            model.addAttribute("qrExists", false);
            model.addAttribute("qrWebPath", null);
            model.addAttribute("qrUpdatedAt", null);
            log.debug("Usuario sin liga asociada, QR no disponible");
        }

        model.addAttribute("todosJugadores", playerService.findAll());

        // Nota: leagueId ya lo tienes, así que puedes usarlo directamente
        List<PlayerDTO> jugadoresDeLaLiga = playerService.findByLeagueId(leagueId); // ojo: si leagueId es null, esto podría fallar
        model.addAttribute("jugadores", jugadoresDeLaLiga);

        // ÚNICO BLOQUE PARA OBTENER LA LIGA
        try {
            LeagueDTO ligaActual = leagueService.getCurrentUserLeague();
            model.addAttribute("liga", ligaActual);
            log.info("Liga obtenida correctamente: {} - {}", ligaActual.getId(), ligaActual.getName());
        } catch (Exception e) {
            log.warn("No se pudo obtener la liga del usuario: {}", e.getMessage());
            model.addAttribute("liga", null);
        }

        if (userDetails != null) {
            PlayerDTO admin = playerService.findByUsername(userDetails.getUsername());
            model.addAttribute("usuarioActual", admin);
        }
    }

    private LeagueDTO obtenerLigaDelAdmin(UserDetailsImpl userDetails) {
        if (userDetails == null) return null;
        try {
            PlayerDTO admin = playerService.findByUsername(userDetails.getUsername());
            if (admin != null && admin.getLeagueId() != null) {
                return leagueService.getLeagueById(admin.getLeagueId());
            }
        } catch (Exception e) {
            log.warn("No se pudo obtener la liga por ID: {}", e.getMessage());
        }
        return null;
    }

    private void cargarInfoPartidosDelMes(Model model) {
        try {
            // antes: LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague(LocalDate.now());
            LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague();
            model.addAttribute("info", info);
            model.addAttribute("partidosDelMes", info.getMatches());

            Map<String, Long> matchCounts = info.getMatches().stream()
                    .collect(Collectors.groupingBy(
                            match -> match.getEstado().name(),
                            Collectors.counting()
                    ));
            model.addAttribute("matchCounts", matchCounts);

            Optional<MatchResumenDTO> actual = info.getMatches().stream()
                    .filter(m -> m.getEstado() == EstadoEncuentro.ACTUAL)
                    .findFirst();
            model.addAttribute("matchActual", actual.orElse(null));

            log.info("Partidos cargados: pendientes={}, actual={}, finalizados={}, cancelados={}",
                    matchCounts.getOrDefault("PENDIENTE", 0L),
                    matchCounts.getOrDefault("ACTUAL", 0L),
                    matchCounts.getOrDefault("FINALIZADO", 0L),
                    matchCounts.getOrDefault("CANCELADO", 0L));
        } catch (Exception e) {
            log.error("Error al obtener información de partidos", e);
            model.addAttribute("info", null);
            model.addAttribute("partidosDelMes", Collections.emptyList());
            model.addAttribute("matchCounts", Collections.emptyMap());
        }
    }

    // ==================== MÉTODOS EXTRACTORES EXISTENTES ====================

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
            // Lista de posibles nombres de getters para el jugador o su ID
            String[] playerGetters = {"getJugador", "getPlayer", "getUser", "getUserDto"};
            for (String getter : playerGetters) {
                try {
                    Method m = r.getClass().getMethod(getter);
                    Object playerObj = m.invoke(r);
                    if (playerObj != null) {
                        // Si es un objeto, intenta obtener su ID
                        try {
                            Method idMethod = playerObj.getClass().getMethod("getId");
                            Object idVal = idMethod.invoke(playerObj);
                            if (idVal instanceof Number) return ((Number) idVal).longValue();
                        } catch (NoSuchMethodException ignored) {}
                        // Si directamente es un número (por si acaso)
                        if (playerObj instanceof Number) return ((Number) playerObj).longValue();
                    }
                } catch (NoSuchMethodException ignored) {}
            }
            // Buscar campos directos que sean ID de jugador
            String[] idGetters = {"getJugadorId", "getPlayerId", "getUserId", "getId"};
            for (String idGetter : idGetters) {
                try {
                    Method m = r.getClass().getMethod(idGetter);
                    Object val = m.invoke(r);
                    if (val instanceof Number) return ((Number) val).longValue();
                } catch (NoSuchMethodException ignored) {}
            }
            // Último recurso: buscar campos públicos o usar reflexión de campo (menos seguro)
            try {
                Field field = r.getClass().getDeclaredField("playerId");
                field.setAccessible(true);
                Object val = field.get(r);
                if (val instanceof Number) return ((Number) val).longValue();
            } catch (NoSuchFieldException | IllegalAccessException ignored) {}
        } catch (Exception e) {
            log.warn("extractPlayerId falló para clase {}: {}", r.getClass().getSimpleName(), e.getMessage());
        }
        return null;
    }

    // ==================== CLASE INTERNA PARA RESULTADOS ====================
    private static class ResultadosEstadisticas {
        long countTotalRegistrados = 0;
        long countConfirmadosPorAsistencia = 0;
        long countConfirmadosPorPago = 0;
        long countPagoInmediato = 0;
        long countPagaraDespues = 0;
        long countPagosMarcados = 0;
        long countPendienteConfirmacion = 0;
        long countSinMarcar = 0;
        int percentConfirmed = 0;
    }

    // ==================== MÉTODOS DE LOS FORMULARIOS (sin cambios) ====================
    // (Aquí van los demás métodos como crearEncuentro, editarEncuentro, etc.)
    // Los he omitido por brevedad, pero deben permanecer igual.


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
    public String mostrarFormCrear(
            // Parámetros opcionales para precarga desde Reservs (NO ALTERAN LA LÓGICA EXISTENTE)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam(required = false) Integer duracion,
            @RequestParam(required = false) String equipoA,
            @RequestParam(required = false) String equipoB,
            @RequestParam(required = false) Integer jugadores,   // no se usa actualmente, se ignora si viene
            Model model, RedirectAttributes redirectAttrs) {

        Optional<Match> existente = matchService.verEncuentroSegunCrud();

        if (existente.isPresent() && existente.get().getEstado() == EstadoEncuentro.ACTUAL) {
            redirectAttrs.addFlashAttribute("alertMessage", "⚠️ Ya existe un encuentro ACTUAL. Ciérralo antes de crear otro.");
            redirectAttrs.addFlashAttribute("alertType", "warning");
            redirectAttrs.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";
        }

        // Obtener la liga activa y sus jugadores
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<PlayerDTO> jugadoresDeLaLiga = playerService.findByLeagueId(leagueId);

        MatchDTO dto = new MatchDTO();
        dto.setEstado(EstadoEncuentro.ACTUAL);
        dto.setGolesEquipoA(0);
        dto.setGolesEquipoB(0);
        dto.setEquipoA(new MatchDTO.EquiposDTO());
        dto.setEquipoB(new MatchDTO.EquiposDTO());
        dto.setNotificarATodos(true);

        // *** PRECARGA DE DATOS SI VIENEN POR PARÁMETRO (SIN AFECTAR EL FLUJO NORMAL) ***
        if (fecha != null) dto.setFecha(fecha);
        if (horaInicio != null) dto.setHoraInicio(horaInicio);
        if (duracion != null) dto.setDuracion(duracion);
        if (equipoA != null) dto.getEquipoA().setNombre(equipoA);
        if (equipoB != null) dto.getEquipoB().setNombre(equipoB);
        // jugadores no se usa actualmente, se ignora intencionalmente

        model.addAttribute("matchDTO", dto);
        model.addAttribute("todosJugadores", jugadoresDeLaLiga);
        return "admin/form-crear-encuentro";
    }

    @PostMapping("/crear-encuentro")
    public String crearEncuentro(@Valid @ModelAttribute("matchDTO") MatchDTO dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttrs) {

        // Obtener el ID de la liga activa al inicio para usarlo en toda la lógica
        Long leagueId = activeLeagueService.getCurrentLeagueId();

        // ---- Validaciones de campos básicos (sin cambios) ----
        if (result.hasErrors()) {
            model.addAttribute("alertMessage", "⚠️ Revisá los campos del formulario.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            // Cargar solo jugadores de la liga activa
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }

        if (dto.getEquipoA() == null || dto.getEquipoA().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El Equipo A necesita un nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoB() == null || dto.getEquipoB().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El Equipo B necesita un nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }
        if (dto.getEquipoA().getNombre().equalsIgnoreCase(dto.getEquipoB().getNombre())) {
            model.addAttribute("alertMessage", "⚠️ Equipo A y Equipo B no pueden llamarse igual.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }

        if (dto.getFecha() == null || dto.getFecha().isBefore(LocalDate.now())) {
            model.addAttribute("alertMessage", "⚠️ La fecha es obligatoria y no puede ser en el pasado.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }
        if (dto.getHoraInicio() == null) {
            model.addAttribute("alertMessage", "⚠️ La hora de inicio es obligatoria.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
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
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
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
                model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
                return "admin/form-crear-encuentro";
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        // Subida de foto (usando leagueId ya obtenido)
        MultipartFile file = dto.getFotoCancha();
        if (file != null && !file.isEmpty()) {
            try {
                String ruta = fileStorageService.guardarArchivo(file, leagueId, "canchas",
                        "cancha_" + dto.getJornada().replaceAll("\\s+", "_"));
                dto.setRutaFotoCancha(ruta);
            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("alertMessage", "❌ Error subiendo la foto de la cancha: " + e.getMessage());
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
                return "admin/form-crear-encuentro";
            }
        }

        // Validación de notificaciones
        if (!dto.isNotificarATodos() && (dto.getJugadoresSeleccionados() == null || dto.getJugadoresSeleccionados().isEmpty())) {
            model.addAttribute("alertMessage", "⚠️ Has elegido enviar a jugadores específicos, pero no seleccionaste ninguno.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        }

        try {
            Match creado = matchService.crearEncuentro(dto);

            // ===== Preparar destinatarios para notificaciones =====
            // ===== Preparar destinatarios para notificaciones =====
            List<Player> todosLosJugadoresLiga = playerService.findPlayersByLeagueId(leagueId);

            List<Player> destinatarios;
            if (dto.isNotificarATodos()) {
                destinatarios = todosLosJugadoresLiga;
            } else {
                List<Long> seleccionados = dto.getJugadoresSeleccionados();
                destinatarios = todosLosJugadoresLiga.stream()
                        .filter(p -> seleccionados.contains(p.getId()))
                        .collect(Collectors.toList());
            }

            // CONVERTIR A DTO ANTES DE ENVIAR
            List<DatosNotificacionJugador> destinatariosDTO = destinatarios.stream()
                    .map(player -> {
                        PersonalData personal = player.getPersonalData();
                        return new DatosNotificacionJugador(
                                personal != null ? personal.getEmail() : null,
                                player.getName() + " " + player.getLastName(),
                                player.getUserName()
                        );
                    })
                    .filter(notifDto -> notifDto.getEmail() != null && !notifDto.getEmail().isBlank()) // ← Cambiado de dto a notifDto
                    .collect(Collectors.toList());

// Enviar notificaciones con DTO
            if (!destinatariosDTO.isEmpty()) {
                notificacionService.enviarInvitacionNuevoEncuentro(creado, destinatariosDTO);
            }

            redirectAttrs.addFlashAttribute("alertMessage", "✅ Encuentro creado con éxito (id: " + creado.getId() + ")");
            redirectAttrs.addFlashAttribute("alertType", "success");
            redirectAttrs.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";

        } catch (ResponseStatusException ex) {
            model.addAttribute("alertMessage", "❌ " + ex.getReason());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
            return "admin/form-crear-encuentro";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", playerService.findByLeagueId(leagueId));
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

        // Obtener jugadores de la liga activa
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<PlayerDTO> jugadoresDeLaLiga = playerService.findByLeagueId(leagueId);
        model.addAttribute("todosJugadores", jugadoresDeLaLiga);

        model.addAttribute("matchDTO", dto);
        return "admin/form-editar-encuentro";
    }

    @PostMapping("/editar-encuentro")
    public String editarEncuentro(@Valid @ModelAttribute("matchDTO") MatchDTO matchDTO,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {

        // Obtener la liga activa (necesaria para recargar jugadores en caso de error)
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        List<PlayerDTO> jugadoresDeLaLiga = playerService.findByLeagueId(leagueId); // Para el modelo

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
            model.addAttribute("todosJugadores", jugadoresDeLaLiga); // Solo jugadores de la liga
            return "admin/form-editar-encuentro";
        }

        // ==================== 3. VALIDACIONES DE NEGOCIO ====================

        // 3.1 Nombres de equipos
        if (matchDTO.getEquipoA() == null || matchDTO.getEquipoA().getNombre() == null
                || matchDTO.getEquipoA().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El nombre del Equipo A es obligatorio.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getEquipoB() == null || matchDTO.getEquipoB().getNombre() == null
                || matchDTO.getEquipoB().getNombre().isBlank()) {
            model.addAttribute("alertMessage", "⚠️ El nombre del Equipo B es obligatorio.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getEquipoA().getNombre().equalsIgnoreCase(matchDTO.getEquipoB().getNombre())) {
            model.addAttribute("alertMessage", "⚠️ Equipo A y Equipo B no pueden ser el mismo nombre.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        }

        // 3.2 Fecha y hora
        if (matchDTO.getFecha() == null || matchDTO.getFecha().isBefore(LocalDate.now())) {
            model.addAttribute("alertMessage", "⚠️ La fecha no puede ser en el pasado.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        }
        if (matchDTO.getHoraInicio() == null) {
            model.addAttribute("alertMessage", "⚠️ La hora de inicio es obligatoria.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        }

        // 3.3 Notificaciones: si se elige enviar a jugadores específicos, debe haber al menos uno seleccionado
        if (!matchDTO.isNotificarATodos() && (matchDTO.getJugadoresSeleccionados() == null || matchDTO.getJugadoresSeleccionados().isEmpty())) {
            model.addAttribute("alertMessage", "⚠️ Has elegido enviar a jugadores específicos, pero no seleccionaste ninguno.");
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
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
                String ruta = fileStorageService.guardarArchivo(file, leagueId, "canchas",
                        "cancha_" + matchDTO.getJornada().replaceAll("\\s+", "_"));
                matchDTO.setRutaFotoCancha(ruta);
            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("alertMessage", "❌ No se pudo subir la imagen: " + e.getMessage());
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                model.addAttribute("todosJugadores", jugadoresDeLaLiga);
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
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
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
            // Preparar lista de destinatarios (solo si se seleccionó notificar)
            if (matchDTO.isNotificarATodos() || (matchDTO.getJugadoresSeleccionados() != null && !matchDTO.getJugadoresSeleccionados().isEmpty())) {
                // Obtener todos los jugadores de la liga como entidades
                List<Player> todosLosJugadoresLiga = playerService.findPlayersByLeagueId(leagueId); // Necesitas este método
                List<Player> destinatarios;
                if (matchDTO.isNotificarATodos()) {
                    destinatarios = todosLosJugadoresLiga;
                } else {
                    List<Long> seleccionados = matchDTO.getJugadoresSeleccionados();
                    destinatarios = todosLosJugadoresLiga.stream()
                            .filter(p -> seleccionados.contains(p.getId()))
                            .collect(Collectors.toList());
                }
                if (!destinatarios.isEmpty()) {
                    // CONVERTIR A DTO ANTES DE ENVIAR
                    List<DatosNotificacionJugador> destinatariosDTO = destinatarios.stream()
                            .map(player -> {
                                PersonalData personal = player.getPersonalData();
                                return new DatosNotificacionJugador(
                                        personal != null ? personal.getEmail() : null,
                                        player.getName() + " " + player.getLastName(),
                                        player.getUserName()
                                );
                            })
                            .filter(notifDto -> notifDto.getEmail() != null && !notifDto.getEmail().isBlank())
                            .collect(Collectors.toList());

                    notificacionService.enviarInvitacionNuevoEncuentro(actualizado, destinatariosDTO);
                }
            }

            redirectAttributes.addFlashAttribute("alertMessage", "✅ Encuentro actualizado con éxito.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/adminHome/admin/panel";

        } catch (ResponseStatusException rse) {
            model.addAttribute("alertMessage", "❌ " + rse.getReason());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
            return "admin/form-editar-encuentro";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("alertMessage", "❌ Ocurrió un error inesperado: " + e.getMessage());
            model.addAttribute("alertType", "danger");
            model.addAttribute("showToast", true);
            model.addAttribute("todosJugadores", jugadoresDeLaLiga);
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
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        if (desde != null && hasta != null) {
            // 🔐 VALIDACIÓN DE SEGURIDAD: rango máximo de 365 días
            if (ChronoUnit.DAYS.between(desde, hasta) > 365) {
                model.addAttribute("error", "El rango de fechas no puede superar 1 año.");
                return "public/encuentros/busqueda-entre-fechas";
            }

            // ✅ Usar el método que trae TODOS los partidos (sin límite de semana)
            List<MatchResumenDTO> encuentros = matchService.obtenerEncuentrosEntreFechasConParticipaciones(desde, hasta);

            // 🔐 LIMITAR resultados a 500 por seguridad (evita sobrecarga)
            if (encuentros.size() > 30) {
                encuentros = encuentros.subList(0, 30);
                model.addAttribute("warning", "Demasiados resultados. Se muestran los primeros 500.");
            }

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

    @PostMapping("/partido/{id}/set-actual")
    public String setActual(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            matchService.cambiarEstadoActual(id);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Partido marcado como ACTUAL");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("alertMessage", "❌ " + e.getReason());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (Exception e) {
            log.error("Error al cambiar estado a ACTUAL", e);
            redirectAttributes.addFlashAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
            redirectAttributes.addFlashAttribute("showToast", true);
        }
        return "redirect:/web/adminHome/admin/panel";
    }

    @GetMapping("/reprocesar-imagenes-canchas")
    @PreAuthorize("hasRole('ADMIN')")  // solo administradores
    @ResponseBody
    public String reprocesarImagenesCanchas() {
        List<Match> todosLosPartidos = matchService.listarTodosLosEncuentros();
        int procesados = 0;
        int errores = 0;

        for (Match partido : todosLosPartidos) {
            String fotoUrl = partido.getFotoCancha();
            if (fotoUrl == null || fotoUrl.isBlank()) continue;

            try {
                Path rutaVieja = fileStorageService.getRutaCompleta(fotoUrl);
                if (rutaVieja == null || !Files.exists(rutaVieja)) {
                    log.warn("No existe archivo para partido {}: {}", partido.getId(), fotoUrl);
                    continue;
                }

                // Leer y optimizar (sobrescribir el mismo archivo, sin cambiar extensión)
                try (InputStream in = Files.newInputStream(rutaVieja)) {
                    BufferedImage img = ImageIO.read(in);
                    if (img == null) throw new IOException("No se pudo leer la imagen");

                    // Determinar formato original por extensión (para mantener la misma)
                    String fileName = rutaVieja.getFileName().toString();
                    String ext = "";
                    int dotIndex = fileName.lastIndexOf('.');
                    if (dotIndex > 0) ext = fileName.substring(dotIndex + 1).toLowerCase();
                    if (!ext.matches("jpg|jpeg|png|webp")) ext = "jpg";
                    if ("jpeg".equals(ext)) ext = "jpg";

                    Thumbnails.of(img)
                            .width(Math.min(img.getWidth(), 1920))
                            .keepAspectRatio(true)
                            .outputFormat(ext)
                            .outputQuality(0.85)
                            .toFile(rutaVieja.toFile());

                    log.info("Reprocesado partido {}: {} (formato {})", partido.getId(), rutaVieja, ext);
                    procesados++;
                }
            } catch (Exception e) {
                errores++;
                log.error("Error reprocesando partido {}: {}", partido.getId(), e.getMessage());
            }
        }

        return String.format("Reprocesamiento completado: %d imágenes optimizadas, %d errores", procesados, errores);
    }

}