package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.dto.RespuestaConvocatoriaDTO;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.domain.model.Convocatoria;
import com.lugo.teams_fc.domain.model.EstadoConvocatoria;
import com.lugo.teams_fc.domain.model.PlayingPosition;
import com.lugo.teams_fc.domain.repositories.ConvocatoriaRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequestMapping("/convocatoria")
@RequiredArgsConstructor
public class ConvocatoriaController {

    private final ConvocatoriaService convocatoriaService;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final UserLeagueRepository userLeagueRepository;
    private final ParticipationService participationService;

    @PostMapping("/admin/convocar")
    public String convocar(@Valid @ModelAttribute ConvocatoriaRequestDTO request,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes,
                           HttpServletRequest httpRequest) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("alertMessage", "Datos inválidos para la convocatoria.");
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            String referer = httpRequest.getHeader("referer");
            if (referer == null || referer.isBlank()) referer = "/player-market/market";
            return "redirect:" + referer;
        }

        try {
            Long adminId = SecurityUtils.getCurrentPlayerId();
            if (adminId == null) {
                redirectAttributes.addFlashAttribute("alertMessage", "Debes iniciar sesión.");
                redirectAttributes.addFlashAttribute("alertType", "error");
                redirectAttributes.addFlashAttribute("showToast", true);
                return "redirect:/web/login";
            }

            Long ligaId = userLeagueRepository.findFirstByPlayerIdAndRole(adminId, "ADMIN")
                    .map(ul -> ul.getLeague().getId())
                    .orElseThrow(() -> new RuntimeException("No eres administrador de ninguna liga."));

            convocatoriaService.crearConvocatoria(request, adminId, ligaId);

            redirectAttributes.addFlashAttribute("alertMessage", "Convocatoria enviada exitosamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
        } catch (Exception e) {
            log.error("Error al convocar", e);
            redirectAttributes.addFlashAttribute("alertMessage", "Error: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
        }

        String referer = httpRequest.getHeader("referer");
        if (referer == null || referer.isBlank()) referer = "/player-market/market";
        return "redirect:" + referer;
    }

    @GetMapping("/respuesta")
    @Transactional(readOnly = true)
    public String mostrarRespuesta(@RequestParam String token, Model model, RedirectAttributes redirectAttributes) {
        var convocatoria = convocatoriaRepository.findByToken(token);
        if (convocatoria.isEmpty()) {
            redirectAttributes.addFlashAttribute("alertMessage", "Token inválido.");
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/";
        }
        Convocatoria c = convocatoria.get();
        if (c.getEstado() != EstadoConvocatoria.PENDIENTE) {
            redirectAttributes.addFlashAttribute("alertMessage", "Esta convocatoria ya fue respondida o cancelada.");
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/";
        }
        if (c.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            redirectAttributes.addFlashAttribute("alertMessage", "La convocatoria ha expirado.");
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/";
        }
        model.addAttribute("convocatoria", c);
        model.addAttribute("token", token);

        // Cargar TODAS las posiciones (sin filtrar por cupo)
        List<PositionDisponibilidadDTO> todasLasPosiciones = Arrays.stream(PlayingPosition.values())
                .map(pos -> new PositionDisponibilidadDTO(pos.name(), 0, 0, 0))
                .collect(Collectors.toList());
        model.addAttribute("posicionesDisponibles", todasLasPosiciones);

        return "mail/respuesta";
    }

    @PostMapping("/responder")
    public String procesarRespuesta(@ModelAttribute RespuestaConvocatoriaDTO respuesta,
                                    RedirectAttributes redirectAttributes) {
        try {
            convocatoriaService.responderConvocatoria(respuesta.getToken(), respuesta.getAccion());

            if ("MIEMBRO".equalsIgnoreCase(respuesta.getAccion())) {
                redirectAttributes.addFlashAttribute("alertMessage", "Aceptaste como miembro. Completa tu registro/login para unirte a la liga.");
                redirectAttributes.addFlashAttribute("alertType", "success");
                redirectAttributes.addFlashAttribute("showToast", true);
                return "redirect:/web/registro?invitacionToken=" + respuesta.getToken();
            }

            if ("INVITADO".equalsIgnoreCase(respuesta.getAccion())) {
                redirectAttributes.addFlashAttribute("alertMessage", "¡Has sido registrado como invitado! Revisa los detalles.");
                redirectAttributes.addFlashAttribute("alertType", "success");
                redirectAttributes.addFlashAttribute("showToast", true);
                return "redirect:/convocatoria/respuesta-exito?token=" + respuesta.getToken();  // ✅ corregido
            }

            // Cualquier otra acción (CANCELAR, etc.)
            redirectAttributes.addFlashAttribute("alertMessage", "Respuesta registrada correctamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-exito";  // ✅ corregido

        } catch (Exception e) {
            log.error("Error al procesar respuesta de convocatoria", e);
            redirectAttributes.addFlashAttribute("alertMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-error?token=" + respuesta.getToken();  // ✅ corregido (asegúrate de tener @GetMapping("/respuesta-error"))
        }
    }

    @GetMapping("/respuesta-exito")
    public String respuestaExito(@RequestParam(required = false) String token,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (token == null || token.isBlank()) {
            // Si no hay token, intentamos mostrar lo que haya en flash (por si vino de otra acción)
            if (!model.containsAttribute("convocatoria")) {
                redirectAttributes.addFlashAttribute("alertMessage", "No se pudo cargar la información de la convocatoria.");
                redirectAttributes.addFlashAttribute("alertType", "error");
                return "redirect:/";
            }
            return "mail/respuesta-exito";
        }

        // Cargar la convocatoria desde la base de datos usando el token
        var convocatoriaOpt = convocatoriaRepository.findByToken(token);
        if (convocatoriaOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("alertMessage", "Convocatoria no encontrada.");
            redirectAttributes.addFlashAttribute("alertType", "error");
            return "redirect:/";
        }

        Convocatoria convocatoria = convocatoriaOpt.get();
        model.addAttribute("convocatoria", convocatoria);
        return "mail/respuesta-exito";
    }

    @PostMapping("/responder-invitado")
    public String responderInvitado(@RequestParam String token,
                                    @RequestParam String posicion,
                                    RedirectAttributes redirectAttributes) {
        try {
            convocatoriaService.responderInvitadoConPosicion(token, posicion);
            redirectAttributes.addFlashAttribute("alertMessage", "¡Participación confirmada como invitado!");
            redirectAttributes.addFlashAttribute("alertType", "success");
            return "redirect:/convocatoria/respuesta-exito?token=" + token;
        } catch (Exception e) {
            log.error("Error al responder como invitado", e);
            redirectAttributes.addFlashAttribute("alertMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            return "redirect:/convocatoria/respuesta?token=" + token;
        }
    }


    // ═══════════════════════════════════════════════════════════════
// AGREGA ESTOS 3 MÉTODOS en ConvocatoriaController.java
// justo antes del cierre de la clase (antes del último "}")
// ═══════════════════════════════════════════════════════════════

    /**
     * Botón "Jugar como invitado" del correo.
     * URL: /convocatoria/accion-invitado?token=XXX
     */
    @GetMapping("/accion-invitado")
    public String accionInvitado(@RequestParam String token,
                                 RedirectAttributes redirectAttributes) {
        try {
            convocatoriaService.responderConvocatoria(token, "INVITADO");
            redirectAttributes.addFlashAttribute("alertMessage", "¡Participación confirmada como invitado!");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-exito?token=" + token;
        } catch (Exception e) {
            log.error("Error accion-invitado: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("alertMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-error?token=" + token;
        }
    }

    /**
     * Botón "Unirme a la liga" del correo.
     * URL: /convocatoria/accion-miembro?token=XXX
     */
    @GetMapping("/accion-miembro")
    public String accionMiembro(@RequestParam String token,
                                RedirectAttributes redirectAttributes) {
        try {
            convocatoriaService.responderConvocatoria(token, "MIEMBRO");
            redirectAttributes.addFlashAttribute("alertMessage", "Aceptaste como miembro. Completa tu registro para unirte.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/web/registro?invitacionToken=" + token;
        } catch (Exception e) {
            log.error("Error accion-miembro: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("alertMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-error?token=" + token;
        }
    }

    /**
     * Botón "Cancelar" del correo.
     * URL: /convocatoria/accion-cancelar?token=XXX
     */
    @GetMapping("/accion-cancelar")
    public String accionCancelar(@RequestParam String token,
                                 RedirectAttributes redirectAttributes) {
        try {
            convocatoriaService.responderConvocatoria(token, "CANCELAR");
            redirectAttributes.addFlashAttribute("alertMessage", "Has cancelado tu participación.");
            redirectAttributes.addFlashAttribute("alertType", "success");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-exito?token=" + token;
        } catch (Exception e) {
            log.error("Error accion-cancelar: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("alertMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
            redirectAttributes.addFlashAttribute("showToast", true);
            return "redirect:/convocatoria/respuesta-error?token=" + token;
        }
    }

    /**
     * Página de error al responder convocatoria.
     * URL: /convocatoria/respuesta-error?token=XXX
     */
    @GetMapping("/respuesta-error")
    public String respuestaError(@RequestParam(required = false) String token, Model model) {
        if (token != null && !token.isBlank()) {
            convocatoriaRepository.findByToken(token).ifPresent(c -> model.addAttribute("convocatoria", c));
        }
        return "mail/respuesta-error";
    }

}