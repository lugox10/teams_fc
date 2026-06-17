package com.lugo.teams_fc.infrastructure.thymeleaf.adminHome;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PositionDisponibilidadDTO;
import com.lugo.teams_fc.application.dto.RespuestaConvocatoriaDTO;
import com.lugo.teams_fc.application.service.serviceImpl.InvitacionService;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
import com.lugo.teams_fc.application.service.services.ParticipationService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.ConvocatoriaRepository;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.UserLeagueRepository;
import com.lugo.teams_fc.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.model.PersonalData;

import java.time.LocalDateTime;
import java.util.*;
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
    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final ParticipationPlayerRepository participationPlayerRepository;
    private final InvitacionService invitacionService;

    @Value("${app.base-url}")
    private String baseUrl;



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
            // 1. Obtener convocatoria para validar cupo
            Convocatoria convocatoria = convocatoriaService.obtenerPorToken(token)
                    .orElseThrow(() -> new RuntimeException("Token inválido"));
            Match encuentro = convocatoria.getEncuentro();

            // 2. Validar cupo antes de procesar
            if (encuentro != null && encuentro.getMatchFormat() != null) {
                int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
                long confirmados = participationService.countConfirmadosByEncuentro(encuentro.getId());
                if (confirmados >= totalJugadores) {
                    redirectAttributes.addFlashAttribute("alertMessage",
                            "❌ El partido ya está completo. No hay cupos disponibles.");
                    redirectAttributes.addFlashAttribute("alertType", "error");
                    redirectAttributes.addFlashAttribute("showToast", true);
                    return "redirect:/convocatoria/respuesta-error?token=" + token;
                }
            }

            // 3. Procesar la confirmación (UNA SOLA VEZ)
            convocatoriaService.responderConvocatoria(token, "INVITADO");

            // 4. Mensaje de éxito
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


    @GetMapping("/convocatoria/confirmar-accion")
    public String confirmarAccion(@RequestParam String token,
                                  @RequestParam String tipo,
                                  Model model) {

        // Obtener la convocatoria para mostrar información relevante
        Convocatoria convocatoria = convocatoriaService.obtenerPorToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token inválido o expirado"));

        String mensajeExplicativo = "";
        String botonTexto = "";
        String siguienteUrl = "";

        switch (tipo.toUpperCase()) {
            case "INVITADO":
                mensajeExplicativo = "⚠️ JUGAR COMO INVITADO ⚠️\n\n" +
                        "✅ Podrás participar en el partido.\n" +
                        "❌ NO se guardará historial de tus goles o asistencias.\n" +
                        "❌ NO aparecerás en rankings de la liga.\n" +
                        "❌ NO podrás consultar tu estadística después.\n\n" +
                        "👉 Si quieres tener historial, elige MIEMBRO y completa tu registro gratuito.";
                botonTexto = "✅ Confirmar como INVITADO (sin historial)";
                siguienteUrl = "/convocatoria/accion-invitado?token=" + token;
                break;

            case "MIEMBRO":
                mensajeExplicativo = "🏆 JUGAR COMO MIEMBRO 🏆\n\n" +
                        "✅ Tus goles y asistencias quedarán registrados.\n" +
                        "✅ Aparecerás en rankings de la liga.\n" +
                        "✅ Podrás ver tu historial completo.\n\n" +
                        "📝 Para jugar como miembro, primero debes:\n" +
                        "   1. Completar tu registro gratuito.\n" +
                        "   2. Unirte a la liga (automático después del registro).\n" +
                        "   3. Confirmar tu asistencia al partido.\n\n" +
                        "🔓 Completar registro es GRATUITO y toma menos de 2 minutos.";
                botonTexto = "📝 Registrarme como MIEMBRO (gratis)";
                siguienteUrl = "/registro-convocatoria?token=" + token + "&ligaId=" + convocatoria.getLiga().getId();
                break;

            case "CANCELAR":
                mensajeExplicativo = "❌ CANCELAR ASISTENCIA ❌\n\n" +
                        "Si cancelas tu asistencia:\n" +
                        "❌ No podrás participar en este partido.\n" +
                        "❌ Tu cupo será liberado para otro jugador.\n\n" +
                        "¿Estás seguro de cancelar?";
                botonTexto = "❌ Sí, cancelar mi asistencia";
                siguienteUrl = "/convocatoria/accion-cancelar?token=" + token;
                break;

            default:
                throw new ResponseStatusException(  HttpStatus.BAD_REQUEST, "Tipo de acción no válido");
        }

        model.addAttribute("mensaje", mensajeExplicativo);
        model.addAttribute("botonTexto", botonTexto);
        model.addAttribute("siguienteUrl", siguienteUrl);
        model.addAttribute("token", token);
        model.addAttribute("tipo", tipo);

        return "convocatoria/confirmar-accion";
    }

    /**
     * Genera un enlace de invitación para un encuentro.
     * Este enlace se puede compartir en grupos de WhatsApp para que cualquier persona
     * pueda unirse como invitado sin necesidad de estar registrado.
     */
    /**
     * Genera un enlace de invitación para un encuentro (para compartir en grupos de WhatsApp).
     * Los invitados que usen este enlace podrán unirse al partido como INVITADOS (sin historial).
     */
    @GetMapping("/admin/generar-invitacion/{encuentroId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String generarInvitacion(@PathVariable Long encuentroId,
                                    RedirectAttributes redirectAttributes,
                                    Model model) {
        try {
            Match encuentro = matchRepository.findById(encuentroId)
                    .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));

            if (encuentro.getEstado() != EstadoEncuentro.ACTUAL) {
                redirectAttributes.addFlashAttribute("alertMessage",
                        "El encuentro debe estar en estado ACTUAL para generar invitaciones.");
                redirectAttributes.addFlashAttribute("alertType", "error");
                return "redirect:/web/adminHome/admin/panel";
            }

            long confirmados = participationService.countConfirmadosByEncuentro(encuentroId);
            int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
            if (confirmados >= totalJugadores) {
                redirectAttributes.addFlashAttribute("alertMessage",
                        "❌ El encuentro ya está completo. No hay cupos disponibles para invitados.");
                redirectAttributes.addFlashAttribute("alertType", "error");
                return "redirect:/web/adminHome/admin/panel";
            }

            String tokenGenerico = "invitacion_" + encuentroId + "_" + System.currentTimeMillis();
            Map<String, Object> params = new HashMap<>();
            params.put("encuentroId", encuentroId);
            String urlInvitacion = buildInvitacionUrl("/convocatoria/invitacion-publica", tokenGenerico, params);

            // 🔥 En lugar de redirigir con mensaje, agregar a model y mostrar modal
            redirectAttributes.addFlashAttribute("enlaceInvitacion", urlInvitacion);
            redirectAttributes.addFlashAttribute("mostrarModalInvitacion", true);
            redirectAttributes.addFlashAttribute("alertMessage", "✅ Enlace generado correctamente.");
            redirectAttributes.addFlashAttribute("alertType", "success");

        } catch (Exception e) {
            log.error("Error al generar enlace de invitación", e);
            redirectAttributes.addFlashAttribute("alertMessage", "Error: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
        }
        return "redirect:/web/adminHome/admin/panel";
    }

    /**
     * Página pública para que invitados se unan a un encuentro.
     * No requiere autenticación. Cualquier persona con el enlace puede acceder.
     */
    @GetMapping("/invitacion-publica")
    public String invitacionPublica(@RequestParam String token,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {

        // 1. Buscar la invitación sin restricciones para poder dar mensaje específico
        Optional<Invitacion> invitacionOpt = invitacionService.findByToken(token);
        if (invitacionOpt.isEmpty()) {
            model.addAttribute("errorMessage", "❌ El enlace de invitación no es válido. Verifica que la URL sea correcta.");
            return "mail/invitacion-error";
        }

        Invitacion invitacion = invitacionOpt.get();

        // 2. Verificar si ya fue usado
        if (invitacion.isUsado()) {
            model.addAttribute("errorMessage", "⚠️ Esta invitación ya fue utilizada por otro jugador. Cada enlace es de un solo uso.");
            return "mail/invitacion-error";
        }

        // 3. Verificar si expiró
        if (invitacion.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            model.addAttribute("errorMessage", "⏰ La invitación ha expirado. El administrador debe generar un nuevo enlace.");
            return "mail/invitacion-error";
        }

        Long encuentroId = invitacion.getEncuentroId();

        // 4. Verificar que el encuentro existe y está ACTIVO
        Match encuentro = matchRepository.findById(encuentroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        if (encuentro.getEstado() != EstadoEncuentro.ACTUAL) {
            model.addAttribute("errorMessage", "📅 El partido ya no está disponible para confirmar asistencia (no está activo).");
            return "mail/invitacion-error";
        }

        // 5. Verificar cupos disponibles
        long confirmados = participationService.countConfirmadosByEncuentro(encuentroId);
        int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
        if (confirmados >= totalJugadores) {
            model.addAttribute("errorMessage", "❌ El partido ya está completo. No hay cupos disponibles para nuevos invitados.");
            return "mail/invitacion-error";
        }

        // 6. Si todo está bien, mostrar el formulario de registro para invitados
        model.addAttribute("encuentro", encuentro);
        model.addAttribute("encuentroId", encuentroId);
        model.addAttribute("tokenInvitacion", token);

        List<PositionDisponibilidadDTO> posiciones = participationService.obtenerPosicionesDisponiblesParaEncuentro(encuentroId);
        model.addAttribute("posicionesDisponibles", posiciones);

        return "mail/invitacion-publica";
    }

    @PostMapping("/confirmar-invitado-publico")
    public String confirmarInvitadoPublico(@RequestParam Long encuentroId,
                                           @RequestParam String username,
                                           @RequestParam(required = false) String referidoPor,
                                           @RequestParam String posicion,
                                           @RequestParam String tokenInvitacion,
                                           RedirectAttributes redirectAttributes) {
        try {
            // 1. Validar token de invitación
            var invitacionOpt = invitacionService.validarToken(tokenInvitacion);
            if (invitacionOpt.isEmpty()) {
                throw new RuntimeException("El enlace de invitación no es válido o ha expirado.");
            }

            // 2. Verificar que el encuentro existe y está ACTIVO
            Match encuentro = matchRepository.findById(encuentroId)
                    .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));
            if (encuentro.getEstado() != EstadoEncuentro.ACTUAL) {
                throw new RuntimeException("El encuentro ya no está disponible para confirmar asistencia.");
            }

            // 3. Validar cupos disponibles (jugadores registrados + invitados ya guardados)
            long confirmados = participationService.countConfirmadosByEncuentro(encuentroId);
            int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
            if (confirmados >= totalJugadores) {
                throw new RuntimeException("❌ No hay cupos disponibles para este encuentro.");
            }

            // 4. Validar formato de username (solo letras, números, mínimo 3)
            if (username == null || !username.matches("^[a-zA-Z0-9áéíóúñÑ]{3,}$")) {
                throw new RuntimeException("El apodo debe tener al menos 3 caracteres (solo letras y números).");
            }

            // 5. Validar posición
            PlayingPosition posicionEnum;
            try {
                posicionEnum = PlayingPosition.valueOf(posicion.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Posición inválida: " + posicion);
            }

            // 6. Asignar equipo por balance (método auxiliar)
            Team equipo = asignarEquipoPorBalance(encuentro);

            // 7. Crear participación SIN jugador, usando campos de invitado
            ParticipationPlayer participacion = ParticipationPlayer.builder()
                    .jugador(null)                       // No asociamos ningún Player
                    .invitadoUsername(username)                           // ← apodo del invitado
                    .invitadoNombre(referidoPor != null && !referidoPor.isBlank()
                            ? referidoPor : "Invitado")           // ← lo que escribe en "referidoPor"
                    .invitadoApellido("Invitado")                         // ← fijo

                    .encuentro(encuentro)
                    .posicionDeJuego(posicionEnum)
                    .asistenciaConfirmada(true)
                    .esInvitado(true)
                    .leagueId(encuentro.getLeagueId())
                    .equipo(equipo)
                    .pagoInmediato(false)
                    .pagaraDespues(false)
                    .confirmadoPorAdmin(false)
                    .cancelada(false)
                    .golesMarcados(0)
                    .asistencias(0)
                    .build();

            participationPlayerRepository.save(participacion);

            // 8. Marcar token como usado
            invitacionService.marcarComoUsado(tokenInvitacion);

            // 9. Registrar quién lo invitó (solo en log)
            if (referidoPor != null && !referidoPor.isBlank()) {
                log.info("Invitado {} (apodo {}) fue referido por {}", username, username, referidoPor);
            }

            // 10. Mensaje de éxito
            redirectAttributes.addFlashAttribute("alertMessage",
                    "✅ ¡Confirmado! Has sido registrado como INVITADO para este partido.");
            redirectAttributes.addFlashAttribute("alertType", "success");

        } catch (Exception e) {
            log.error("Error al confirmar invitado público", e);
            redirectAttributes.addFlashAttribute("alertMessage", "Error: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "error");
        }
        return "redirect:/convocatoria/exito-invitado";
    }

    // ==================== MÉTODO AUXILIAR (asignación de equipo) ====================
    /**
     * Asigna al invitado al equipo que tenga menos confirmados (jugadores + invitados).
     * Copiado desde ConvocatoriaServiceImpl y adaptado para usar participationPlayerRepository.
     */
    private Team asignarEquipoPorBalance(Match encuentro) {
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();
        if (equipoA == null || equipoB == null) {
            throw new RuntimeException("Equipos no configurados en el encuentro");
        }

        List<ParticipationPlayer> confirmados = participationPlayerRepository.findByEncuentroIdAndCanceladaFalse(encuentro.getId())
                .stream()
                .filter(p -> p.isAsistenciaConfirmada())
                .collect(Collectors.toList());

        long countA = confirmados.stream()
                .filter(p -> p.getEquipo() != null && equipoA.getId().equals(p.getEquipo().getId()))
                .count();
        long countB = confirmados.stream()
                .filter(p -> p.getEquipo() != null && equipoB.getId().equals(p.getEquipo().getId()))
                .count();

        return (countA <= countB) ? equipoA : equipoB;
    }

    @GetMapping("/exito-invitado")
    public String exitoInvitado() {
        return "mail/exito-invitado";   // en lugar de "convocatoria/exito-invitado"
    }

    /**
     * Genera un enlace de invitación para un encuentro (devuelve JSON para AJAX)
     */
    @GetMapping("/admin/generar-invitacion-json/{encuentroId}")
    @ResponseBody
    @PreAuthorize("hasAnyRole('ADMIN')")
    public Map<String, String> generarInvitacionJson(@PathVariable Long encuentroId) {
        Map<String, String> response = new HashMap<>();
        try {
            Match encuentro = matchRepository.findById(encuentroId)
                    .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));

            if (encuentro.getEstado() != EstadoEncuentro.ACTUAL) {
                response.put("error", "El encuentro debe estar en estado ACTUAL para generar invitaciones.");
                return response;
            }

            long confirmados = participationService.countConfirmadosByEncuentro(encuentroId);
            int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
            if (confirmados >= totalJugadores) {
                response.put("error", "❌ El encuentro ya está completo. No hay cupos disponibles.");
                return response;
            }

            // Crear invitación en BD con UUID y expiración
            Invitacion invitacion = invitacionService.crearInvitacion(encuentroId);
            String urlInvitacion = buildInvitacionUrl("/convocatoria/invitacion-publica", invitacion.getToken());

            response.put("enlace", urlInvitacion);
            response.put("exito", "true");

        } catch (Exception e) {
            log.error("Error al generar enlace de invitación", e);
            response.put("error", e.getMessage());
        }
        return response;
    }

    /**
     * Construye una URL limpia para invitaciones, evitando dobles barras.
     * @param path la ruta relativa (ej. "/convocatoria/invitacion-publica")
     * @param token el token de invitación (opcional, puede ser null)
     * @return URL completa lista para usar
     */
    private String buildInvitacionUrl(String path, String token) {
        // Normalizar baseUrl: eliminar cualquier barra al final
        String normalizedBase = (baseUrl != null) ? baseUrl.replaceAll("/+$", "") : "";

        // Normalizar path: asegurar que empiece con una sola barra
        String normalizedPath = path.startsWith("/") ? path : "/" + path;

        // Construir la URL base
        String url = normalizedBase + normalizedPath;

        // Agregar token si existe
        if (token != null && !token.isBlank()) {
            url += "?token=" + token;
        }

        return url;
    }

    /**
     * Versión con parámetros adicionales (ej. encuentroId)
     */
    private String buildInvitacionUrl(String path, String token, Map<String, Object> extraParams) {
        String url = buildInvitacionUrl(path, token);
        if (extraParams != null && !extraParams.isEmpty()) {
            String query = extraParams.entrySet().stream()
                    .map(e -> e.getKey() + "=" + e.getValue())
                    .collect(Collectors.joining("&"));
            url += (url.contains("?") ? "&" : "?") + query;
        }
        return url;
    }
}