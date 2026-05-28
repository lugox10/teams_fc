package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

    import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
    import com.lugo.teams_fc.application.dto.DeudaAdminDTO;
    import com.lugo.teams_fc.application.dto.DeudaInfoDTO;
    import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
    import com.lugo.teams_fc.application.service.services.MatchService;
    import com.lugo.teams_fc.application.service.services.ParticipationService;
    import com.lugo.teams_fc.application.service.services.PlayerService;
    import com.lugo.teams_fc.application.service.services.PlayerStatsService;
    import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
    import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
    import com.lugo.teams_fc.application.service.storage.PaymentService;
    import com.lugo.teams_fc.application.service.storage.QrStorageService;
    import com.lugo.teams_fc.domain.model.EstadoEncuentro;
    import com.lugo.teams_fc.domain.model.Match;
    import com.lugo.teams_fc.domain.model.ParticipationPlayer;
    import com.lugo.teams_fc.domain.model.PaymentProofEntity;
    import com.lugo.teams_fc.domain.repositories.PaymentProofRepository;
    import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
    import com.lugo.teams_fc.security.UserDetailsImpl;
    import jakarta.servlet.http.HttpServletRequest;
    import org.springframework.web.servlet.support.RequestContextUtils;

    import jakarta.validation.Valid;
    import org.slf4j.Logger;
    import org.slf4j.LoggerFactory;
    import org.springframework.security.core.annotation.AuthenticationPrincipal;
    import org.springframework.security.core.userdetails.UserDetails;
    import org.springframework.stereotype.Controller;
    import org.springframework.ui.Model;
    import org.springframework.validation.BindingResult;
    import org.springframework.web.bind.annotation.*;
    import org.springframework.web.multipart.MultipartFile;
    import org.springframework.web.servlet.mvc.support.RedirectAttributes;

    import java.time.LocalDateTime;
    import java.util.*;

@Controller
    @RequestMapping("/web/player")
    public class HomePlayerController {

        private static final long NO_MATCH_ID = -1L;
        private static final Logger logger = LoggerFactory.getLogger(HomePlayerController.class);
        private final PlayerServiceImpl playerServiceImpl;
        private final PlayerService playerService;
        private final PlayerStatsService statsService;
        private final MatchService matchService;
        private final ParticipationService participationService;
        private final PaymentService paymentService; // <- nueva dependencia
        private final QrStorageService qrStorageService;
    private final ActiveLeagueService activeLeagueService;
    private final UserLeagueRepository userLeagueRepository;
    private final PaymentProofRepository paymentProofRepository;


        public HomePlayerController(PlayerServiceImpl playerServiceImpl,
                                    PlayerService playerService,
                                    PlayerStatsService statsService,
                                    MatchService matchService,
                                    ParticipationService participationService,
                                    PaymentService paymentService, QrStorageService qrStorageService, ActiveLeagueService activeLeagueService, UserLeagueRepository userLeagueRepository, PaymentProofRepository paymentProofRepository) { // inyectar
            this.playerServiceImpl = playerServiceImpl;
            this.playerService = playerService;
            this.statsService = statsService;
            this.matchService = matchService;
            this.participationService = participationService;
            this.paymentService = paymentService;
            this.qrStorageService = qrStorageService;
            this.activeLeagueService = activeLeagueService;
            this.userLeagueRepository = userLeagueRepository;
            this.paymentProofRepository = paymentProofRepository;
        }


    @GetMapping("/home")
    public String homePlayer(@AuthenticationPrincipal UserDetailsImpl user,
                             HttpServletRequest request,
                             Model model) {

        manejarFlashAttributes(request, model);

        String username = user.getUsername();
        model.addAttribute("userName", username);
        model.addAttribute("rol", "JUGADOR");
        model.addAttribute("player", playerService.findByUsername(username));

        Long leagueId = activeLeagueService.getCurrentLeagueId();
        CurrentMatchStatusDTO statusDTO = matchService.getCurrentMatchStatus(leagueId);
        model.addAttribute("matchStatus", statusDTO);

        if (statusDTO.isActive()) {
            cargarDatosPartidoActivo(model, username);
        } else {
            cargarDatosPartidoNoActivo(model);
        }

        cargarDatosComunes(model, username, leagueId);

        // ✅ Solo las deudas del jugador (no del admin)

        List<ParticipationPlayer> deudas = participationService.findDeudasPendientesByLeague(leagueId);
        List<DeudaAdminDTO> deudasAdmin = convertToDeudaAdminDTO(deudas);
        model.addAttribute("deudasPendientesAdmin", deudasAdmin);
        return "player/home-player";
    }

    private List<DeudaAdminDTO> convertToDeudaAdminDTO(List<ParticipationPlayer> deudas) {
        List<DeudaAdminDTO> result = new ArrayList<>();
        for (ParticipationPlayer deuda : deudas) {
            Long playerId = deuda.getJugador().getId();
            Long matchId = deuda.getEncuentro().getId();

            Optional<PaymentProofEntity> proofOpt = paymentProofRepository
                    .findFirstByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);
            boolean hasProof = proofOpt.isPresent();
            String proofPath = null;
            LocalDateTime uploadedAt = null;
            if (hasProof) {
                String rawPath = proofOpt.get().getImagePath();
                proofPath = (rawPath != null && !rawPath.startsWith("/uploads/")) ? "/uploads/" + rawPath : rawPath;
                uploadedAt = proofOpt.get().getUploadedAt();
            }

            DeudaAdminDTO dto = DeudaAdminDTO.builder()
                    .jugadorUsername(deuda.getJugador().getUserName())
                    .encuentroJornada(deuda.getEncuentro().getJornada())
                    .encuentroFecha(deuda.getEncuentro().getFecha().atStartOfDay())
                    .encuentroId(matchId)
                    .hasPaymentProof(hasProof)
                    .paymentProofPath(proofPath)
                    .paymentProofUploadedAt(uploadedAt)
                    .build();
            result.add(dto);
        }
        return result;
    }

    private void manejarFlashAttributes(HttpServletRequest request, Model model) {
        Map<String, ?> flashMap = RequestContextUtils.getInputFlashMap(request);
        if (flashMap != null) {
            Object alertMessage = flashMap.get("alertMessage");
            model.addAttribute("alertMessage", alertMessage != null ? alertMessage.toString() : null);

            Object alertType = flashMap.get("alertType");
            model.addAttribute("alertType", alertType != null ? alertType.toString() : "info");

            Object showToast = flashMap.get("showToast");
            model.addAttribute("showToast", Boolean.valueOf(String.valueOf(showToast)));

            Object openConfirmModal = flashMap.get("openConfirmModal");
            model.addAttribute("openConfirmModal", Boolean.valueOf(String.valueOf(openConfirmModal)));
        } else {
            model.addAttribute("showToast", false);
            model.addAttribute("openConfirmModal", false);
            model.addAttribute("alertType", "info");
        }
    }

    private void cargarDatosPartidoActivo(Model model, String username) {
        Match match = matchService.verEncuentroSegunCrud().orElse(null);
        model.addAttribute("match", match);
        model.addAttribute("jugadoresConfirmados", matchService.listarConfirmadosDelEncuentroActual());

        List<PositionDisponibilidadDTO> posiciones = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
        model.addAttribute("posicionesDisponibles", posiciones);
        model.addAttribute("participacion", new ParticipationConfirmationDTO());

        int totalCupos = posiciones.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
        int totalOcupados = posiciones.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
        model.addAttribute("totalCupos", totalCupos);
        model.addAttribute("totalOcupados", totalOcupados);

        int porcentajeOcupados = totalCupos > 0 ? (int) ((totalOcupados * 100.0) / totalCupos) : 0;
        String ocupacionNivel = porcentajeOcupados < 50 ? "success" : porcentajeOcupados < 80 ? "warning" : "danger";
        model.addAttribute("ocupacionNivel", ocupacionNivel);

        cargarDatosPago(model, match, username);
    }

    private void cargarDatosPartidoNoActivo(Model model) {
        model.addAttribute("match", null);
        model.addAttribute("jugadoresConfirmados", Collections.emptyList());
        model.addAttribute("posicionesDisponibles", Collections.emptyList());
        model.addAttribute("totalCupos", 0);
        model.addAttribute("totalOcupados", 0);
        model.addAttribute("ocupacionNivel", "secondary");

        MatchPaymentDTO matchPayment = new MatchPaymentDTO();
        matchPayment.setMatchId(NO_MATCH_ID);
        matchPayment.setJugadores(Collections.emptyList());
        model.addAttribute("matchPayment", matchPayment);
        model.addAttribute("miPago", null);
    }

    private void cargarDatosPago(Model model, Match match, String username) {
        MatchPaymentDTO matchPayment = null;
        if (match != null && match.getId() != null) {
            try {
                matchPayment = paymentService.getPaymentStatus(match.getId());
            } catch (Exception e) {
                logger.warn("No se pudo obtener MatchPaymentDTO para matchId {}: {}", match.getId(), e.getMessage());
                matchPayment = new MatchPaymentDTO();
                matchPayment.setMatchId(match.getId());
                matchPayment.setJugadores(Collections.emptyList());
            }
        } else {
            matchPayment = new MatchPaymentDTO();
            matchPayment.setMatchId(NO_MATCH_ID);
            matchPayment.setJugadores(Collections.emptyList());
        }
        model.addAttribute("matchPayment", matchPayment);

        MatchPaymentDTO.PlayerPaymentDTO miPago = null;
        if (matchPayment.getJugadores() != null) {
            miPago = matchPayment.getJugadores().stream()
                    .filter(p -> username.equalsIgnoreCase(p.getUserName()))
                    .findFirst().orElse(null);
        }
        model.addAttribute("miPago", miPago);
    }

    private void cargarDatosComunes(Model model, String username, Long leagueId) {

        // =========================
        // Stats del jugador
        // =========================
        try {
            PlayerStatsDTO stats = statsService.obtenerStatsPorUsername(username);

            ParticipationStatusDTO estado =
                    participationService.obtenerEstadoDetalladoParticipacion(username);

            stats.setParticipationStatus(estado);

            model.addAttribute("stats", stats);

        } catch (Exception e) {

            model.addAttribute("stats", new PlayerStatsDTO());
        }

        // =========================
        // Estado detallado participación
        // =========================
        try {

            ParticipationStatusDTO estadoParticipacion =
                    participationService.obtenerEstadoDetalladoParticipacion(username);

            model.addAttribute("estadoParticipacion", estadoParticipacion);

        } catch (Exception e) {

            model.addAttribute("estadoParticipacion",
                    new ParticipationStatusDTO());
        }

        // =========================
        // QR de la liga
        // =========================
        String qrPath = null;
        LocalDateTime qrUpdatedAt = null;

        try {

            qrPath = qrStorageService.getQrPathForLeague(leagueId);

            qrUpdatedAt = qrStorageService.getQrUpdatedAtForLeague(leagueId);

        } catch (Exception ex) {

            logger.debug("No se pudo obtener QR de la liga: {}", ex.getMessage());
        }

        if (qrPath != null
                && !qrPath.startsWith("http")
                && !qrPath.startsWith("/")) {

            qrPath = "/uploads/" + qrPath;
        }

        model.addAttribute("qrWebPath", qrPath);
        model.addAttribute("qrUpdatedAt", qrUpdatedAt);

        // =========================
        // Confirmación actual
        // =========================
        boolean yaConfirmado =
                participationService
                        .obtenerEstadoDetalladoParticipacion(username)
                        .isConfirmado();

        model.addAttribute("yaConfirmado", yaConfirmado);

        // =========================
        // Deudas pendientes
        // =========================
        model.addAttribute(
                "deudasPendientes",
                participationService.findDeudasPendientes(username)
        );

        // =========================
        // Partidos del mes
        // =========================
        LeagueMatchesInfoDTO info =
                matchService.getMatchesInfoForCurrentLeague();

        List<MatchResumenDTO> partidos = info.getMatches();

        model.addAttribute("partidosDelMes", partidos);

        model.addAttribute(
                "matchActual",
                partidos.stream()
                        .filter(p -> p.getEstado() == EstadoEncuentro.ACTUAL)
                        .findFirst()
                        .orElse(null)
        );

        model.addAttribute(
                "otrosPartidos",
                partidos.stream()
                        .filter(p -> p.getEstado() != EstadoEncuentro.ACTUAL)
                        .toList()
        );

        // =========================
        // Posiciones disponibles
        // =========================
        try {

            List<PositionDisponibilidadDTO> posicionesDisponibles =
                    participationService
                            .obtenerPosicionesDisponiblesDelEncuentroActual();

            model.addAttribute(
                    "posicionesDisponibles",
                    posicionesDisponibles
            );

        } catch (Exception e) {

            model.addAttribute(
                    "posicionesDisponibles",
                    Collections.emptyList()
            );
        }

        // =========================
        // DTO confirmación
        // =========================
        model.addAttribute(
                "participacion",
                new ParticipationConfirmationDTO()
        );
    }

    @PostMapping("/actualizarFoto")
        public String actualizarFotoWeb(
                @RequestParam("file") MultipartFile archivo,
                @AuthenticationPrincipal UserDetails userDetails,
                RedirectAttributes redirectAttributes) {

            try {
                playerServiceImpl.guardarFotoJugador(userDetails.getUsername(), archivo);
                redirectAttributes.addFlashAttribute("success", "Foto actualizada correctamente");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("error", "Error al subir la foto: " + e.getMessage());
            }

            return "redirect:/web/player/perfil";
        }


        @GetMapping("/perfil")
        public String perfilPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
            PlayerDTO player = playerService.findByUsername(user.getUsername());

            // Evita NullPointer en la vista Thymeleaf si no hay datos personales aún
            if (player.getPersonalData() == null) {
                player.setPersonalData(new PersonalDataDTO());
            }

            model.addAttribute("player", player);

            try {
                model.addAttribute("stats", statsService.obtenerStatsPorUsername(user.getUsername()));
            } catch (Exception e) {
                model.addAttribute("stats", new PlayerStatsDTO());
            }

            // ✅ NUEVO: Verificar si el jugador pertenece a alguna liga
            Long playerId = user.getPlayer().getId();  // El UserDetailsImpl tiene el Player original con ID
            boolean hasLeague = userLeagueRepository.existsByPlayerId(playerId);
            model.addAttribute("hasLeague", hasLeague);

            return "player/perfil";
        }

        @PostMapping("/actualizar")
        public String actualizarPerfilDesdeWeb(
                @ModelAttribute("jugador") @Valid PlayerEditProfileDTO dto,
                BindingResult result,
                @RequestParam("nuevaFoto") MultipartFile nuevaFoto,
                Model model,
                @AuthenticationPrincipal UserDetails userDetails,
                RedirectAttributes redirectAttributes) {

            // Siempre agregar posiciones si la vista las necesita (opcional)
            // model.addAttribute("positions", PlayingPosition.values());

            // Si hay errores de validación, mostrar toast y volver al formulario
            if (result.hasErrors()) {
                model.addAttribute("alertMessage", "❌ Por favor, corrige los errores en el formulario");
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                return "player/editarPerfil"; // misma vista
            }

            try {
                // Actualizar perfil (incluye foto si se subió)
                playerServiceImpl.actualizarPerfilCompleto(userDetails.getUsername(), dto, nuevaFoto);

                // Éxito: redirigir al perfil con mensaje toast
                redirectAttributes.addFlashAttribute("alertMessage", "✅ Perfil actualizado correctamente");
                redirectAttributes.addFlashAttribute("alertType", "success");
                redirectAttributes.addFlashAttribute("showToast", true);
                return "redirect:/web/player/perfil";

            } catch (Exception e) {
                // Error inesperado: mostrar toast en la misma página
                model.addAttribute("alertMessage", "❌ Error inesperado: " + e.getMessage());
                model.addAttribute("alertType", "danger");
                model.addAttribute("showToast", true);
                return "player/editarPerfil";
            }
        }


        @GetMapping("/perfil/editar")
        public String mostrarFormularioEdicion(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
            PlayerDTO player = playerService.findByUsername(user.getUsername());
            PlayerEditProfileDTO dto = playerServiceImpl.mapearAEditProfile(player);
            model.addAttribute("jugador", dto);
            return "player/editarPerfil";
        }

        @GetMapping("/stats")
        public String statsPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
            PlayerStatsDTO statsDto;
            try {
                statsDto = statsService.obtenerStatsPorUsername(user.getUsername());
            } catch (IllegalStateException e) {
                statsDto = new PlayerStatsDTO();
                statsDto.setUserName(user.getUsername());
            }
            // Agregar datos completos para la vista de stats (igual que PlayerStatsWebController)
            PlayerDTO player = playerService.findByUsername(user.getUsername());
            if (player == null) {
                player = new PlayerDTO();
                player.setUserName(user.getUsername());
            }
            if (player.getPersonalData() == null) {
                player.setPersonalData(new PersonalDataDTO());
            }
            ParticipationStatusDTO estado = new ParticipationStatusDTO();
            try {
                ParticipationStatusDTO tmp = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
                if (tmp != null) estado = tmp;
            } catch (Exception e) {
                estado = new ParticipationStatusDTO();
            }
            List<PositionDisponibilidadDTO> posicionesDisponibles;
            try {
                posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
                if (posicionesDisponibles == null) posicionesDisponibles = java.util.Collections.emptyList();
            } catch (Exception e) {
                posicionesDisponibles = java.util.Collections.emptyList();
            }
            model.addAttribute("player", player);
            model.addAttribute("stats", statsDto);
            model.addAttribute("estadoParticipacion", estado);
            model.addAttribute("posicionesDisponibles", posicionesDisponibles);
            model.addAttribute("participacion", new ParticipationConfirmationDTO());


            String qrPath = null;
            try {
                Long leagueId = activeLeagueService.getCurrentLeagueId();
                if (leagueId != null) {
                    qrPath = qrStorageService.getQrPathForLeague(leagueId);
                    if (qrPath != null && !qrPath.startsWith("http") && !qrPath.startsWith("/")) {
                        qrPath = "/uploads/" + qrPath;
                    }
                }
            } catch (Exception e) {
                qrPath = null;
            }
            model.addAttribute("qrWebPath", qrPath);
            return "player/player-stats";
        }
    }
