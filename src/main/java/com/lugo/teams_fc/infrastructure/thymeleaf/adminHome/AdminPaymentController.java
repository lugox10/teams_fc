package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.security.UserDetailsImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.Optional;

@Slf4j
@Controller
@RequestMapping("/web/player/payments")
@PreAuthorize("hasRole('PLAYER')")
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final MatchService matchService; // para obtener match actual y su id



    public AdminPaymentController(PaymentService paymentService, MatchService matchService) {
        this.paymentService = paymentService;
        this.matchService = matchService;
    }

    @GetMapping("/{matchId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String showPaymentPage(@PathVariable Long matchId, Model model, RedirectAttributes ra) {
        if (!paymentService.hayEncuentro(matchId)) {
            ra.addFlashAttribute("info", "No existe el encuentro especificado.");
            return "redirect:/web/adminHome/admin/panel";
        }

        MatchPaymentDTO dto = paymentService.getPaymentStatus(matchId);
        model.addAttribute("matchPayment", dto);

        long countTotal = (dto.getJugadores() == null) ? 0 : dto.getJugadores().size();
        long countPagoInmediato = (dto.getJugadores() == null) ? 0 :
                dto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagoInmediato).count();
        long countPagaraDespues = (dto.getJugadores() == null) ? 0 :
                dto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isPagaraDespues).count();
        long countConfirmados = (dto.getJugadores() == null) ? 0 :
                dto.getJugadores().stream().filter(MatchPaymentDTO.PlayerPaymentDTO::isConfirmadoPorAdmin).count();

        model.addAttribute("countTotalConfirmados", countTotal);
        model.addAttribute("countPagadoInmediato", countPagoInmediato);
        model.addAttribute("countPagaraDespues", countPagaraDespues);
        model.addAttribute("countConfirmados", countConfirmados);

        return "payments/paymentPage"; // vista admin de pagos
    }


    // Mostrar la página de pagos del encuentro actual (Player Home -> ver QR)
    @GetMapping("/encuentro-actual")
    public String showPaymentForPlayer(Model model, @AuthenticationPrincipal UserDetailsImpl user) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            model.addAttribute("matchPayment", new MatchPaymentDTO());
            return "payments/playerPaymentPage";
        }
        Match m = optional.get();
        MatchPaymentDTO dto = paymentService.getPaymentStatus(m.getId());
        model.addAttribute("matchPayment", dto);

        // opcional: identificar el PlayerPaymentDTO del usuario para mostrar su estado "miPago"
        MatchPaymentDTO.PlayerPaymentDTO miPago = null;
        if (dto.getJugadores() != null) {
            for (MatchPaymentDTO.PlayerPaymentDTO p : dto.getJugadores()) {
                if (p.getUserName() != null && p.getUserName().equalsIgnoreCase(user.getUsername())) {
                    miPago = p;
                    break;
                }
            }
        }
        model.addAttribute("miPago", miPago);
        return "payments/playerPaymentPage";
    }

    // El jugador marca que pagó inmediato
    @PostMapping("/encuentro-actual/pagar-inmediato")
    public String marcarPagoInmediato(@AuthenticationPrincipal UserDetailsImpl user, RedirectAttributes ra) {
        Optional<Match> optional = matchService.verEncuentroSegunCrud();
        if (optional.isEmpty()) {
            ra.addFlashAttribute("error", "No hay encuentro actual.");
            return "redirect:/web/player/home";
        }
        Long matchId = optional.get().getId();
        paymentService.registrarPagoInmediato(user.getUsername(), matchId);
        ra.addFlashAttribute("success", "Se registró tu indicación: Pago inmediato. Admin verificará.");
        return "redirect:/web/player/home";
    }

    // El jugador marca que pagará después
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
}

