package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.dto.RespuestaConvocatoriaDTO;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
import com.lugo.teams_fc.domain.model.Convocatoria;
import com.lugo.teams_fc.domain.model.EstadoConvocatoria;
import com.lugo.teams_fc.domain.repositories.ConvocatoriaRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Slf4j
@Controller
@RequestMapping("/convocatoria")
@RequiredArgsConstructor
public class ConvocatoriaController {

    private final ConvocatoriaService convocatoriaService;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final UserLeagueRepository userLeagueRepository;

    @PostMapping("/admin/convocar")
    @ResponseBody
    public ResponseEntity<?> convocar(@RequestBody ConvocatoriaRequestDTO request) {
        try {
            Long adminId = SecurityUtils.getCurrentPlayerId();
            if (adminId == null) {
                return ResponseEntity.status(401).body("No autenticado");
            }
            // Obtener liga del admin (la primera en la que es admin)
            Long ligaId = userLeagueRepository.findFirstByPlayerIdAndRole(adminId, "ADMIN")
                    .map(ul -> ul.getLeague().getId())
                    .orElseThrow(() -> new RuntimeException("No eres administrador de ninguna liga"));

            Convocatoria convocatoria = convocatoriaService.crearConvocatoria(request, adminId, ligaId);
            return ResponseEntity.ok().body("Convocatoria enviada exitosamente");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/respuesta")
    public String mostrarRespuesta(@RequestParam String token, Model model) {
        var convocatoria = convocatoriaRepository.findByToken(token);
        if (convocatoria.isEmpty()) {
            model.addAttribute("error", "Token inválido");
            return "convocatoria/respuesta-error";
        }
        Convocatoria c = convocatoria.get();
        if (c.getEstado() != EstadoConvocatoria.PENDIENTE) {
            model.addAttribute("error", "Esta convocatoria ya fue respondida o cancelada");
            return "convocatoria/respuesta-error";
        }
        if (c.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            model.addAttribute("error", "La convocatoria ha expirado");
            return "convocatoria/respuesta-error";
        }
        model.addAttribute("convocatoria", c);
        model.addAttribute("token", token);
        return "convocatoria/respuesta";
    }

    @PostMapping("/responder")
    public String procesarRespuesta(@ModelAttribute RespuestaConvocatoriaDTO respuesta, Model model) {
        try {
            convocatoriaService.responderConvocatoria(respuesta.getToken(), respuesta.getAccion());
            if ("MIEMBRO".equalsIgnoreCase(respuesta.getAccion())) {
                // Redirigir a registro/login con el token para asociar después
                return "redirect:/web/registro?invitacionToken=" + respuesta.getToken();
            }
            model.addAttribute("mensaje", "Respuesta registrada correctamente");
            return "convocatoria/respuesta-exito";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "convocatoria/respuesta-error";
        }
    }
}