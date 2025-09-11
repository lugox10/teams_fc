package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.security.UserDetailsImpl;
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
@RequestMapping("/web/payments")   // <-- ruta pública para pagos
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final MatchService matchService; // para obtener match actual y su id

    public AdminPaymentController(PaymentService paymentService, MatchService matchService) {
        this.paymentService = paymentService;
        this.matchService = matchService;
    }

    /**
     * Vista administrativa del estado de pagos para un match concreto.
     * Solo ADMIN puede ver esta página.
     */
    @GetMapping("/{matchId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String showPaymentPage(@PathVariable Long matchId, Model model, RedirectAttributes ra) {
        if (!paymentService.hayEncuentro(matchId)) {
            ra.addFlashAttribute("info", "No existe el encuentro especificado.");
            return "redirect:/web/adminHome/admin/panel";
        }

        // obtenemos DTO compuesto (pagos + participación)
        MatchPaymentDTO dto = paymentService.getPaymentStatus(matchId);
        model.addAttribute("matchPayment", dto);

        // adicional: exponer la entidad Match para que la plantilla muestre jornada, fecha, etc.
        Optional<Match> optionalMatch = matchService.obtenerPorId(matchId); // crea/usa método en MatchService si no existe
        optionalMatch.ifPresent(m -> model.addAttribute("match", m));

        // lista para la tabla (usamos la misma lista de jugadores del DTO)
        List<MatchPaymentDTO.PlayerPaymentDTO> jugadores = (dto.getJugadores() == null) ? List.of() : dto.getJugadores();
        model.addAttribute("jugadoresConfirmados", jugadores);
        model.addAttribute("jugadores", jugadores); // para la pestaña "todos" (versión simplificada)

        long countTotal = jugadores.size();
        long countPagoInmediato = jugadores.stream().filter(p -> Boolean.TRUE.equals(p.isPagoInmediato())).count();
        long countPagaraDespues = jugadores.stream().filter(p -> Boolean.TRUE.equals(p.isPagaraDespues())).count();
        long countConfirmados = jugadores.stream().filter(p -> Boolean.TRUE.equals(p.isConfirmadoPorAdmin())).count();
        long countPendienteConfirmacion = countTotal - countConfirmados;


        model.addAttribute("countTotalConfirmados", countTotal);
        model.addAttribute("countPagadoInmediato", countPagoInmediato);
        model.addAttribute("countPagaraDespues", countPagaraDespues);
        model.addAttribute("countConfirmados", countConfirmados);
        model.addAttribute("countPendienteConfirmacion", countPendienteConfirmacion);

        return "payments/paymentPage";
    }

    /**
     * Muestra la vista de pago para el player (encuentro actual).
     * Accesible para players autenticados (no necesita @PreAuthorize explícito aquí).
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

        // identificar el pago del usuario (miPago)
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
     * Ruta: POST /web/payments/encuentro-actual/pagar-inmediato
     */
    @PostMapping("/encuentro-actual/pagar-inmediato")
    public String marcarPagoInmediato(@AuthenticationPrincipal UserDetailsImpl user, RedirectAttributes ra) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            ra.addFlashAttribute("error", "No hay encuentro actual.");
            return "redirect:/web/player/home";
        }
        Long matchId = optional.get().getId();
        // Normalizar username igual que en el servicio/repo
        String username = user.getUsername();
        paymentService.registrarPagoInmediato(username, matchId);
        ra.addFlashAttribute("success", "Se registró tu indicación: Pago inmediato. Admin verificará.");
        return "redirect:/web/player/home";
    }

    /**
     * El jugador marca que pagará después.
     * Ruta: POST /web/payments/encuentro-actual/pagara-despues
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

    @PostMapping("/{matchId}/player/{username}")
    public String actualizarPagoJugador(
            @PathVariable Long matchId,
            @PathVariable String username,
            @RequestParam(value = "pagoInmediato", required = false, defaultValue = "false") boolean pagoInmediato,
            @RequestParam(value = "pagaraDespues", required = false, defaultValue = "false") boolean pagaraDespues,
            RedirectAttributes ra) {

        try {
            if (pagoInmediato) {
                paymentService.registrarPagoInmediato(username, matchId);
                ra.addFlashAttribute("success", "Se registró tu indicación: Pago inmediato. Admin verificará.");
            } else if (pagaraDespues) {
                paymentService.marcarPagaraDespues(username, matchId);
                ra.addFlashAttribute("success", "Se registró tu indicación: Paga después.");
            } else {
                // alternativa: actualizar directamente con updatePlayerPayment si querés manejar flags combinados
                paymentService.updatePlayerPayment(matchId, username, false, false, false);
                ra.addFlashAttribute("info", "Estado de pago actualizado.");
            }
        } catch (Exception ex) {
            log.error("Error al actualizar pago para {} en match {}: {}", username, matchId, ex.getMessage());
            ra.addFlashAttribute("error", "No se pudo registrar la indicación de pago. Verifica tu participación.");
        }
        return "redirect:/web/player/home";
    }


    // Nota: las rutas de admin para confirmar pagos o subir QR quedan en controladores admin:
    // - Confirmar pago manual: POST /web/payments/admin/{matchId}/confirm/{username}  (añadir si lo necesitás)
    // - Subida QR (mantenerla en tu AdminController original)
}
