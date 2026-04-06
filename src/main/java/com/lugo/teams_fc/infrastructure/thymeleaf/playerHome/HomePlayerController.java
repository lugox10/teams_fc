package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

    import com.lugo.teams_fc.application.dto.DTOsTeamsFC.*;
    import com.lugo.teams_fc.application.dto.suscriptionDTO.LeagueMatchesInfoDTO;
    import com.lugo.teams_fc.application.service.MatchService;
    import com.lugo.teams_fc.application.service.ParticipationService;
    import com.lugo.teams_fc.application.service.PlayerService;
    import com.lugo.teams_fc.application.service.PlayerStatsService;
    import com.lugo.teams_fc.application.service.league.ActiveLeagueService;
    import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
    import com.lugo.teams_fc.application.service.storage.PaymentService;
    import com.lugo.teams_fc.application.service.storage.QrStorageService;
    import com.lugo.teams_fc.domain.model.EstadoEncuentro;
    import com.lugo.teams_fc.domain.model.Match;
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

    import java.time.LocalDate;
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


        public HomePlayerController(PlayerServiceImpl playerServiceImpl,
                                    PlayerService playerService,
                                    PlayerStatsService statsService,
                                    MatchService matchService,
                                    ParticipationService participationService,
                                    PaymentService paymentService, QrStorageService qrStorageService, ActiveLeagueService activeLeagueService) { // inyectar
            this.playerServiceImpl = playerServiceImpl;
            this.playerService = playerService;
            this.statsService = statsService;
            this.matchService = matchService;
            this.participationService = participationService;
            this.paymentService = paymentService;
            this.qrStorageService = qrStorageService;
            this.activeLeagueService = activeLeagueService;
        }


        @GetMapping("/home")
        public String homePlayer(@AuthenticationPrincipal UserDetailsImpl user,
                                 HttpServletRequest request,
                                 Model model) {

            // --- DEBUG: leer flash attributes de forma segura ---
            Map<String, ?> flashMap = RequestContextUtils.getInputFlashMap(request);
            System.out.println("FLASH MAP (homePlayer) = " + flashMap);

            if (flashMap != null) {
                Object fm = flashMap.get("alertMessage");
                if (fm != null) model.addAttribute("alertMessage", String.valueOf(fm));

                Object ft = flashMap.get("alertType");
                model.addAttribute("alertType", ft != null ? String.valueOf(ft) : "info");

                boolean fShow = Boolean.TRUE.equals(flashMap.get("showToast"))
                        || "true".equalsIgnoreCase(String.valueOf(flashMap.get("showToast")));
                model.addAttribute("showToast", fShow);

                boolean fModal = Boolean.TRUE.equals(flashMap.get("openConfirmModal"))
                        || "true".equalsIgnoreCase(String.valueOf(flashMap.get("openConfirmModal")));
                model.addAttribute("openConfirmModal", fModal);
            } else {
                model.addAttribute("showToast", false);
                model.addAttribute("openConfirmModal", false);
                model.addAttribute("alertType", "info");
            }

            // ... continúa con el resto de tu lógica (player, match, etc.)





            model.addAttribute("userName", user.getUsername());
            model.addAttribute("rol", "JUGADOR");
            model.addAttribute("player", playerService.findByUsername(user.getUsername()));

            Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();

            if (optionalMatch.isPresent()) {
                Match match = optionalMatch.get();
                model.addAttribute("match", match);

                // Jugadores confirmados
                List<JugadorParaRegistroDTO> jugadoresConfirmados = matchService.listarConfirmadosDelEncuentroActual();
                model.addAttribute("jugadoresConfirmados", jugadoresConfirmados);

                // Posiciones disponibles
                List<PositionDisponibilidadDTO> posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
                model.addAttribute("posicionesDisponibles", posicionesDisponibles);
                model.addAttribute("participacion", new ParticipationConfirmationDTO());

                // Totales
                int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
                int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();
                model.addAttribute("totalCupos", totalCupos);
                model.addAttribute("totalOcupados", totalOcupados);

                // Semáforo
                int porcentajeOcupados = totalCupos > 0 ? (int) ((totalOcupados * 100.0) / totalCupos) : 0;
                String ocupacionNivel = porcentajeOcupados < 50 ? "success" : porcentajeOcupados < 80 ? "warning" : "danger";
                model.addAttribute("ocupacionNivel", ocupacionNivel);

                // --- PROTECCIÓN: solo llamar al paymentService si match.getId() != null
                MatchPaymentDTO matchPayment = null;
                if (match.getId() != null) {
                    try {
                        matchPayment = paymentService.getPaymentStatus(match.getId());
                    } catch (Exception e) {
                        // loguear y crear uno vacío para no romper la UI
                        logger.warn("No se pudo obtener MatchPaymentDTO para matchId {}: {}", match.getId(), e.getMessage());
                        matchPayment = new MatchPaymentDTO();
                        matchPayment.setMatchId(match.getId());
                        matchPayment.setJugadores(Collections.emptyList());
                    }
                } else {
                    // match existe pero no tiene id persistido
                    logger.warn("Match obtenido sin id (match no persistido). Se omite llamada a paymentService.");
                    matchPayment = new MatchPaymentDTO();
                    matchPayment.setMatchId(NO_MATCH_ID);
                    matchPayment.setJugadores(Collections.emptyList());
                }
                model.addAttribute("matchPayment", matchPayment);

                // --- Buscar el estado de pago del usuario logueado (miPago)
                MatchPaymentDTO.PlayerPaymentDTO miPago = null;
                if (matchPayment.getJugadores() != null) {
                    for (MatchPaymentDTO.PlayerPaymentDTO p : matchPayment.getJugadores()) {
                        if (p.getUserName() != null && p.getUserName().equalsIgnoreCase(user.getUsername())) {
                            miPago = p;
                            break;
                        }
                    }
                }
                model.addAttribute("miPago", miPago);

            } else {
                // No hay encuentro: valores por defecto seguros
                model.addAttribute("match", null);
                model.addAttribute("jugadoresConfirmados", Collections.emptyList());
                model.addAttribute("posicionesDisponibles", Collections.emptyList());
                model.addAttribute("totalCupos", 0);
                model.addAttribute("totalOcupados", 0);
                model.addAttribute("ocupacionNivel", "secondary");

                // agregar matchPayment vacío con id señal -1 para que Thymeleaf no rompa
                MatchPaymentDTO matchPayment = new MatchPaymentDTO();
                matchPayment.setMatchId(NO_MATCH_ID);
                matchPayment.setJugadores(Collections.emptyList());
                model.addAttribute("matchPayment", matchPayment);

                model.addAttribute("miPago", null);
            }

            try {
                PlayerStatsDTO stats = statsService.obtenerStatsPorUsername(user.getUsername());

                // 🟢 Aquí obtenemos el estado de participación del jugador
                ParticipationStatusDTO estado = participationService.obtenerEstadoDetalladoParticipacion(user.getUsername());
                stats.setParticipationStatus(estado);

                model.addAttribute("stats", stats);
            } catch (Exception e) {
                model.addAttribute("stats", new PlayerStatsDTO());
            }

// --- QR global (normalizar ruta para Thymeleaf)
            // --- QR de la liga (específico, no global)
            String qrPath = null;
            LocalDateTime qrUpdatedAt = null;
            try {
                Long leagueId = activeLeagueService.getCurrentLeagueId();
                if (leagueId != null) {
                    qrPath = qrStorageService.getQrPathForLeague(leagueId);
                    qrUpdatedAt = qrStorageService.getQrUpdatedAtForLeague(leagueId);
                }
            } catch (Exception ex) {
                logger.debug("No se pudo obtener QR de la liga: {}", ex.getMessage());
            }
// Normalizar para Thymeleaf
            if (qrPath != null && !qrPath.startsWith("http") && !qrPath.startsWith("/")) {
                qrPath = "/uploads/" + qrPath;
            }
            model.addAttribute("qrWebPath", qrPath);
            model.addAttribute("qrUpdatedAt", qrUpdatedAt);

            boolean yaConfirmado =
                    participationService.obtenerEstadoDetalladoParticipacion(user.getUsername())
                            .isConfirmado();
            model.addAttribute("yaConfirmado", yaConfirmado);



            List<ParticipationPlayerDTO> deudasPendientes = participationService.findDeudasPendientes(user.getUsername());
            model.addAttribute("deudasPendientes", deudasPendientes);

            // Después de obtener optionalMatch y antes del return
            LeagueMatchesInfoDTO info = matchService.getMatchesInfoForCurrentLeague();
            List<MatchResumenDTO> todosLosPartidos = info.getMatches();

// Separar el partido actual (si existe) de los demás
            MatchResumenDTO matchActual = null;
            List<MatchResumenDTO> otrosPartidos = new ArrayList<>();
            for (MatchResumenDTO partido : todosLosPartidos) {
                if (partido.getEstado() == EstadoEncuentro.ACTUAL) {
                    matchActual = partido;
                } else {
                    otrosPartidos.add(partido);
                }
            }

            model.addAttribute("matchActual", matchActual);
            model.addAttribute("otrosPartidos", otrosPartidos);
            model.addAttribute("partidosDelMes", todosLosPartidos);
            model.addAttribute("participacion", new ParticipationConfirmationDTO());// opcional
            return "player/home-player";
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

            //  Evita NullPointer en la vista Thymeleaf si no hay datos personales aún
            if (player.getPersonalData() == null) {
                player.setPersonalData(new PersonalDataDTO());
            }

            model.addAttribute("player", player);

            try {
                model.addAttribute("stats", statsService.obtenerStatsPorUsername(user.getUsername()));
            } catch (Exception e) {
                model.addAttribute("stats", new PlayerStatsDTO());
            }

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
            return "/player/editarPerfil"; // asegúrate de tener esta vista HTML en templates/web/player/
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
            // No se agrega estadoPago aquí porque solo aplica para admin/estadísticas avanzadas

            // Al final del método, antes del return
            // QR de la liga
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
