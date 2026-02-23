package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PaymentStatsDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


import java.util.List;
import java.util.Optional;

@Slf4j
@Controller
@RequestMapping("/web/payments")
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final MatchService matchService;

    public AdminPaymentController(PaymentService paymentService, MatchService matchService) {
        this.paymentService = paymentService;
        this.matchService = matchService;
    }

    @GetMapping("/{matchId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String showPaymentPage(@PathVariable Long matchId,
                                  @RequestParam(value = "filter", required = false) String filter,
                                  Model model,
                                  RedirectAttributes ra) {
        if (!paymentService.hayEncuentro(matchId)) {
            ra.addFlashAttribute("info", "No existe el encuentro especificado.");
            return "redirect:/web/adminHome/admin/panel";
        }

        MatchPaymentDTO dto = paymentService.getPaymentStatus(matchId);
        if (dto == null) dto = new MatchPaymentDTO();
        if (dto.getJugadores() == null) dto.setJugadores(java.util.Collections.emptyList());
        model.addAttribute("matchPayment", dto);

        matchService.obtenerPorId(matchId).ifPresent(m -> model.addAttribute("match", m));

        List<MatchPaymentDTO.PlayerPaymentDTO> todos = dto.getJugadores();

        List<MatchPaymentDTO.PlayerPaymentDTO> confirmados = paymentService.getConfirmedPlayersForMatch(matchId);
        if (confirmados == null) confirmados = List.of();

        PaymentStatsDTO stats = paymentService.getPaymentStats(matchId);
        if (stats == null) stats = PaymentStatsDTO.builder().build();

        int percentConfirmed = 0;
        long totalRegistrados = stats.getTotalRegistrados();
        if (totalRegistrados > 0) {
            percentConfirmed = (int) Math.round((stats.getConfirmadosPorAsistencia() * 100.0) / totalRegistrados);
        }

        long totalPlayersApp = paymentService.countTotalPlayersApp();

        model.addAttribute("countTotalRegistrados", stats.getTotalRegistrados());
        model.addAttribute("countConfirmadosPorAsistencia", stats.getConfirmadosPorAsistencia());
        model.addAttribute("countConfirmadosPorPago", stats.getConfirmadosPorPago());
        model.addAttribute("countPagoInmediato", stats.getPagoInmediato());
        model.addAttribute("countPagaraDespues", stats.getPagaraDespues());
        model.addAttribute("countPagosMarcados", stats.getPagosMarcados());
        model.addAttribute("countPendientesConfirmacion", stats.getPendientesConfirmacion());
        model.addAttribute("countSinMarcar", stats.getSinMarcar());

        model.addAttribute("percentConfirmed", percentConfirmed);
        model.addAttribute("totalPlayersApp", totalPlayersApp);

        model.addAttribute("jugadores", todos);
        model.addAttribute("jugadoresConfirmados", confirmados);

        String active = (filter == null || filter.isBlank()) ? "confirmadosAsistencia" : filter;
        model.addAttribute("activeFilter", active);

        List<MatchPaymentDTO.PlayerPaymentDTO> filtered;
        switch (active) {
            case "confirmadosPago":
                filtered = todos.stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isConfirmadoPorAdmin).toList();
                break;
            case "pagoInmediato":
                filtered = todos.stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagoInmediato).toList();
                break;
            case "pagosMarcados":
                filtered = todos.stream().filter(p -> p.isPagoInmediato() || p.isPagaraDespues()).toList();
                break;
            case "pagaraDespues":
                filtered = todos.stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagaraDespues).toList();
                break;
            case "pendientes":
                filtered = todos.stream().filter(p -> p.isPagoInmediato() && !p.isConfirmadoPorAdmin()).toList();
                break;
            case "sinMarcar":
                filtered = todos.stream().filter(p -> !p.isPagoInmediato() && !p.isPagaraDespues()).toList();
                break;
            case "confirmadosAsistencia":
                filtered = confirmados;
                break;
            case "todos":
            default:
                filtered = todos;
                break;
        }
        model.addAttribute("filteredJugadores", filtered);

        log.info("### DEBUG PaymentStats: {}", stats);
        log.info("### DEBUG Payment page - total={} confirmedByAssist={} byPayment={} percent={} confirmedListSize={} todosSize={}",
                stats.getTotalRegistrados(), stats.getConfirmadosPorAsistencia(), stats.getConfirmadosPorPago(),
                percentConfirmed, confirmados.size(), todos.size());

        return "payments/paymentPage";
    }




    /**
     * Muestra la vista de pago para el player (encuentro actual).
     */
    @GetMapping("/encuentro-actual")
    public String showPaymentForPlayer(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            model.addAttribute("matchPayment", new MatchPaymentDTO());
            model.addAttribute("miPago", null);
            return "payments/playerPaymentPage";
        }
        Match m = optional.get();
        MatchPaymentDTO dto = paymentService.getPaymentStatus(m.getId());
        model.addAttribute("matchPayment", dto);

        MatchPaymentDTO.PlayerPaymentDTO miPago = null;
        if (dto.getJugadores() != null && user != null && user.getUsername() != null) {
            String me = user.getUsername().trim().toLowerCase();
            for (MatchPaymentDTO.PlayerPaymentDTO p : dto.getJugadores()) {
                String candidate = (p.getUserName() != null) ? p.getUserName().trim().toLowerCase() : "";
                if (candidate.equals(me)) {
                    miPago = p;
                    break;
                }
            }
        }
        model.addAttribute("miPago", miPago);
        return "payments/playerPaymentPage";
    }

    /**
     * El jugador marca que pagó inmediato.
     */
    @PostMapping("/encuentro-actual/pagar-inmediato")
    public String marcarPagoInmediato(@AuthenticationPrincipal UserDetailsImpl user, RedirectAttributes ra) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            ra.addFlashAttribute("error", "No hay encuentro actual.");
            return "redirect:/web/player/home";
        }
        Long matchId = optional.get().getId();
        String username = user.getUsername();
        paymentService.registrarPagoInmediato(username, matchId);
        ra.addFlashAttribute("success", "Se registró tu indicación: Pago inmediato. Admin verificará.");
        return "redirect:/web/player/home";
    }

    /**
     * El jugador marca que pagará después.
     */
    @PostMapping("/encuentro-actual/pagara-despues")
    public String marcarPagaraDespues(@AuthenticationPrincipal UserDetailsImpl user, RedirectAttributes ra) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            ra.addFlashAttribute("error", "No hay encuentro actual.");
            return "redirect:/web/player/home";
        }
        paymentService.marcarPagaraDespues(user.getUsername(), optional.get().getId());
        ra.addFlashAttribute("success", "Se registró tu indicación: Paga después.");
        return "redirect:/web/player/home";
    }

    /**
     * Endpoint que usan los players (y potencialmente formularios): actualiza según flags.
     * Redirige al referer cuando esté presente para no romper flujo admin accidental.
     */
    @PostMapping("/{matchId}/player/{username}")
    public String actualizarPagoJugador(
            @PathVariable Long matchId,
            @PathVariable String username,
            @RequestParam(value = "pagoInmediato", required = false, defaultValue = "false") boolean pagoInmediato,
            @RequestParam(value = "pagaraDespues", required = false, defaultValue = "false") boolean pagaraDespues,
            RedirectAttributes ra,
            HttpServletRequest request) {

        try {
            if (pagoInmediato) {
                paymentService.registrarPagoInmediato(username, matchId);
                ra.addFlashAttribute("success", "Se registró indicación: Pago inmediato. Admin verificará.");
            } else if (pagaraDespues) {
                paymentService.marcarPagaraDespues(username, matchId);
                ra.addFlashAttribute("success", "Se registró indicación: Paga después.");
            } else {
                paymentService.updatePlayerPayment(matchId, username, false, false, false);
                ra.addFlashAttribute("info", "Estado de pago actualizado.");
            }
        } catch (Exception ex) {
            log.error("Error al actualizar pago para {} en match {}: {}", username, matchId, ex.getMessage());
            ra.addFlashAttribute("error", "No se pudo registrar la indicación de pago. Verifica tu participación.");
        }

        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        } else {
            return "redirect:/web/player/home";
        }
    }

    // ---------- RUTAS ADMIN (solo ADMIN) ----------
    @PostMapping("/admin/{matchId}/player/marcar-pago-inmediato")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminMarcarPagoInmediato(@PathVariable Long matchId,
                                           @RequestParam("username") String username,
                                           @RequestParam("setTo") boolean setTo,
                                           RedirectAttributes ra) {
        try {
            paymentService.adminSetPagoInmediato(matchId, username, setTo);
            ra.addFlashAttribute("toastMessage", "✅ Marcado Pago Inmediato para " + username);
            ra.addFlashAttribute("toastType", "success");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "❌ No se pudo marcar pago inmediato: " + ex.getMessage());
        }
        return "redirect:/web/payments/" + matchId;
    }

    @PostMapping("/admin/{matchId}/player/marcar-pagara-despues")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminMarcarPagaraDespues(@PathVariable Long matchId,
                                           @RequestParam("username") String username,
                                           @RequestParam("setTo") boolean setTo,
                                           RedirectAttributes ra) {
        try {
            paymentService.adminSetPagaraDespues(matchId, username, setTo);
            ra.addFlashAttribute("toastMessage", "✅ Marcado Paga Después para " + username);
            ra.addFlashAttribute("toastType", "success");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "❌ No se pudo marcar pagará después: " + ex.getMessage());
        }
        return "redirect:/web/payments/" + matchId;
    }

    @PostMapping("/admin/{matchId}/player/confirmar")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminConfirmarPago(@PathVariable Long matchId,
                                     @RequestParam("username") String username,
                                     RedirectAttributes ra) {
        try {
            paymentService.adminConfirmPayment(matchId, username);
            ra.addFlashAttribute("toastMessage", "✅ Pago confirmado por admin: " + username);
            ra.addFlashAttribute("toastType", "success");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "❌ No se pudo confirmar el pago: " + ex.getMessage());
        }
        return "redirect:/web/payments/" + matchId;
    }

    @PostMapping("/admin/{matchId}/player/revertir-confirmacion")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminRevertirConfirmacion(@PathVariable Long matchId,
                                            @RequestParam("username") String username,
                                            RedirectAttributes ra) {
        try {
            paymentService.adminRevertConfirmPayment(matchId, username);
            ra.addFlashAttribute("toastMessage", "⚠️ Confirmación revertida para: " + username);
            ra.addFlashAttribute("toastType", "warning");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "❌ No se pudo revertir confirmación: " + ex.getMessage());
        }
        return "redirect:/web/payments/" + matchId;
    }

}
