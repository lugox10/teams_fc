package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
import com.lugo.teams_fc.application.service.services.EmailService;
import com.lugo.teams_fc.domain.model.*;
import com.lugo.teams_fc.domain.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConvocatoriaServiceImpl implements ConvocatoriaService {

    private final ConvocatoriaRepository convocatoriaRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;
    private final MatchRepository encuentroRepository;
    private final ParticipationPlayerRepository participationRepository;
    private final UserLeagueRepository userLeagueRepository;
    private final PlayerMarketProfileRepository playerMarketProfileRepository;
    private final TemplateEngine templateEngine;
    private final EmailService emailService;
    private final WhatsAppService whatsAppService;


    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.mail.from:noreply@teams-fc.com}")
    private String mailFrom;

    private static final long EXPIRACION_HORAS = 24;

    // ------------------ Crear convocatoria ------------------
    @Override
    @Transactional
    public Convocatoria crearConvocatoria(ConvocatoriaRequestDTO request, Long adminId, Long ligaId) {
        Player admin = playerRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Administrador no encontrado"));
        Player jugador = playerRepository.findById(request.getJugadorId())
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
        League liga = leagueRepository.findById(ligaId)
                .orElseThrow(() -> new RuntimeException("Liga no encontrada"));

        boolean esAdmin = userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(adminId, ligaId, "ADMIN");
        if (!esAdmin) throw new RuntimeException("No tienes permisos para convocar en esta liga");

        var perfilOpt = playerMarketProfileRepository.findByPlayerId(jugador.getId());
        if (perfilOpt.isEmpty() || !perfilOpt.get().isAcceptsInvitations())
            throw new RuntimeException("Este jugador no acepta invitaciones");

        Match encuentro = null;
        if (request.getEncuentroId() != null) {
            encuentro = encuentroRepository.findById(request.getEncuentroId())
                    .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));
        } else {
            List<Match> matches = encuentroRepository.findByLeagueIdAndEstado(ligaId, EstadoEncuentro.ACTUAL);
            if (!matches.isEmpty()) encuentro = matches.get(0);
        }

        // ========== VALIDACIONES PREVIAS AL ENVÍO ==========
        if (encuentro != null) {
            // 1. Verificar si el jugador ya tiene una participación activa en este encuentro
            List<ParticipationPlayer> participaciones = participationRepository
                    .findAllByJugadorIdAndEncuentroId(jugador.getId(), encuentro.getId());
            boolean yaParticipa = participaciones.stream()
                    .anyMatch(p -> !p.isCancelada() && p.isAsistenciaConfirmada());
            if (yaParticipa) {
                throw new RuntimeException("El jugador " + jugador.getName() + " ya está confirmado en este encuentro. No es necesario convocarlo.");
            }

            // 2. Evitar múltiples convocatorias pendientes para el mismo jugador y encuentro
            boolean yaTieneConvocatoriaPendiente = convocatoriaRepository.existsByJugadorIdAndEncuentroIdAndEstado(
                    jugador.getId(), encuentro.getId(), EstadoConvocatoria.PENDIENTE);
            if (yaTieneConvocatoriaPendiente) {
                throw new RuntimeException("Ya existe una invitación pendiente para este jugador en este encuentro. Espera a que expire o sea respondida.");
            }
        }
        // ==================================================

        String token = UUID.randomUUID().toString();
        Convocatoria convocatoria = Convocatoria.builder()
                .liga(liga)
                .encuentro(encuentro)
                .jugador(jugador)
                .admin(admin)
                .token(token)
                .estado(EstadoConvocatoria.PENDIENTE)
                .fechaEnvio(LocalDateTime.now())
                .fechaExpiracion(LocalDateTime.now().plusHours(EXPIRACION_HORAS))
                .mensajePersonalizado(request.getMensajePersonalizado())
                .build();

        Convocatoria saved = convocatoriaRepository.save(convocatoria);
        enviarEmailConvocatoria(jugador, liga, encuentro, token, request.getMensajePersonalizado());

        // ========== NUEVO: Envío de WhatsApp ==========
        if (jugador.getPersonalData() != null && jugador.getPersonalData().getTelefono() != null
                && !jugador.getPersonalData().getTelefono().isBlank()) {
            String mensajeWhatsApp = construirMensajeWhatsApp(
                    jugador.getName(),
                    liga.getName(),
                    encuentro,
                    token
            );
            whatsAppService.enviarMensajeWhatsApp(jugador.getPersonalData().getTelefono(), mensajeWhatsApp);
        }

        return saved;
    }

    // ------------------ Envío de email con botones directos ------------------
    private void enviarEmailConvocatoria(Player jugador, League liga, Match encuentro, String token, String mensajePersonalizado) {
        try {
            // ✅ NUEVA VALIDACIÓN: asegurar que el jugador tiene datos de contacto
            if (jugador.getPersonalData() == null || jugador.getPersonalData().getEmail() == null) {
                log.error("No se puede enviar email: el jugador {} no tiene datos de contacto (email)", jugador.getId());
                throw new RuntimeException("El jugador no tiene dirección de correo registrada.");
            }

            Context context = new Context();
            context.setVariable("jugadorNombre", jugador.getName() + " " + (jugador.getLastName() != null ? jugador.getLastName() : ""));
            context.setVariable("ligaNombre", liga.getName());
            context.setVariable("encuentro", encuentro);
            context.setVariable("mensajePersonalizado", mensajePersonalizado);

            // URLs de acción directa
            // URLs con página intermedia (en lugar de acción directa)
            String urlInvitado = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/convocatoria/confirmar-accion")
                    .queryParam("token", token)
                    .queryParam("tipo", "INVITADO")
                    .build().toUriString();

            String urlMiembro = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/convocatoria/confirmar-accion")
                    .queryParam("token", token)
                    .queryParam("tipo", "MIEMBRO")
                    .build().toUriString();

            String urlCancelar = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/convocatoria/confirmar-accion")
                    .queryParam("token", token)
                    .queryParam("tipo", "CANCELAR")
                    .build().toUriString();

            context.setVariable("urlInvitado", urlInvitado);
            context.setVariable("urlMiembro", urlMiembro);
            context.setVariable("urlCancelar", urlCancelar);

            String htmlContent = templateEngine.process("mail/convocatoria-email", context);
            String subject = "⚽ Has sido convocado para un partido - Teams FC";

            // Envío usando el servicio unificado (ya configurado para Brevo)
            emailService.sendRawSmtpEmail(jugador.getPersonalData().getEmail(), subject, htmlContent);
            log.info("Email de convocatoria enviado a {}", jugador.getPersonalData().getEmail());
        } catch (Exception e) {
            log.error("Error al enviar email de convocatoria: {}", e.getMessage());
            throw new RuntimeException("No se pudo enviar la invitación por correo.");
        }
    }


    // ------------------ Responder convocatoria (unificado) ------------------
    @Override
    @Transactional
    public void responderConvocatoria(String token, String accion) {
        Convocatoria convocatoria = convocatoriaRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token inválido o expirado"));

        if (convocatoria.getEstado() != EstadoConvocatoria.PENDIENTE)
            throw new RuntimeException("Esta convocatoria ya fue respondida o cancelada");
        if (convocatoria.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            convocatoria.setEstado(EstadoConvocatoria.EXPIRADO);
            convocatoriaRepository.save(convocatoria);
            throw new RuntimeException("La convocatoria ha expirado");
        }

        convocatoria.setFechaRespuesta(LocalDateTime.now());

        switch (accion.toUpperCase()) {
            case "INVITADO":
                convocatoria.setEstado(EstadoConvocatoria.ACEPTADO_INVITADO);
                convocatoriaRepository.save(convocatoria);
                crearParticipacionInvitado(convocatoria, null); // sin posición
                break;
            case "MIEMBRO":
                convocatoria.setEstado(EstadoConvocatoria.ACEPTADO_MIEMBRO);
                convocatoriaRepository.save(convocatoria);
                // Redirección al registro se maneja en el controlador
                break;
            case "CANCELAR":
                convocatoria.setEstado(EstadoConvocatoria.CANCELADO);
                convocatoriaRepository.save(convocatoria);
                break;
            default:
                throw new RuntimeException("Acción no válida");
        }
    }

    // ------------------ Crear participación de invitado (con o sin posición) ------------------
    private void crearParticipacionInvitado(Convocatoria convocatoria, PlayingPosition posicion) {
        Match encuentro = convocatoria.getEncuentro();
        if (encuentro == null) throw new RuntimeException("No hay encuentro asociado a esta convocatoria");

        // ✅ NUEVA VALIDACIÓN: evitar NPE si el encuentro no tiene formato
        if (encuentro.getMatchFormat() == null) {
            throw new RuntimeException("El encuentro no tiene un formato definido (MatchFormat es null). " +
                    "No se puede determinar el número de jugadores.");
        }

        // 1. Validar cupo total del encuentro
        int totalJugadores = encuentro.getMatchFormat().getPlayersPerTeam() * 2;
        long totalConfirmados = participationRepository.findByEncuentroIdAndCanceladaFalse(encuentro.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .count();
        if (totalConfirmados >= totalJugadores) {
            throw new RuntimeException("El encuentro ya está completo (" + totalJugadores + " jugadores). No hay más cupos.");
        }

        // 2. Asignar equipo por balance (el que tenga menos confirmados)
        Team equipo = asignarEquipoPorBalance(encuentro);

        // 3. Construir participación (con o sin posición)
        ParticipationPlayer.ParticipationPlayerBuilder builder = ParticipationPlayer.builder()
                .jugador(convocatoria.getJugador())
                .encuentro(encuentro)
                .equipo(equipo)
                .asistenciaConfirmada(true)
                .cancelada(false)
                .esInvitado(true)
                .leagueId(convocatoria.getLiga().getId())
                .pagoInmediato(false)
                .pagaraDespues(false)
                .confirmadoPorAdmin(false);

        if (posicion != null) builder.posicionDeJuego(posicion);

        participationRepository.save(builder.build());
    }

    // ------------------ Asignar equipo por balance (solo jugadores confirmados) ------------------
    private Team asignarEquipoPorBalance(Match encuentro) {
        Team equipoA = encuentro.getEquipoA();
        Team equipoB = encuentro.getEquipoB();
        if (equipoA == null || equipoB == null)
            throw new RuntimeException("Equipos no configurados en el encuentro");

        List<ParticipationPlayer> confirmados = participationRepository.findByEncuentroIdAndCanceladaFalse(encuentro.getId())
                .stream()
                .filter(ParticipationPlayer::isAsistenciaConfirmada)
                .collect(Collectors.toList());

        long countA = confirmados.stream()
                .filter(p -> p.getEquipo() != null && equipoA.getId().equals(p.getEquipo().getId()))
                .count();
        long countB = confirmados.stream()
                .filter(p -> p.getEquipo() != null && equipoB.getId().equals(p.getEquipo().getId()))
                .count();

        return (countA <= countB) ? equipoA : equipoB;
    }

    // ------------------ Método para responder con posición (si se usa modal legacy) ------------------
    @Override
    @Transactional
    public void responderInvitadoConPosicion(String token, String posicionStr) {
        Convocatoria convocatoria = convocatoriaRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token inválido o expirado"));

        if (convocatoria.getEstado() != EstadoConvocatoria.PENDIENTE)
            throw new RuntimeException("Esta convocatoria ya fue respondida o cancelada");
        if (convocatoria.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            convocatoria.setEstado(EstadoConvocatoria.EXPIRADO);
            convocatoriaRepository.save(convocatoria);
            throw new RuntimeException("La convocatoria ha expirado");
        }

        PlayingPosition posicion;
        try {
            posicion = PlayingPosition.valueOf(posicionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Posición inválida: " + posicionStr);
        }

        convocatoria.setEstado(EstadoConvocatoria.ACEPTADO_INVITADO);
        convocatoria.setFechaRespuesta(LocalDateTime.now());
        convocatoriaRepository.save(convocatoria);

        crearParticipacionInvitado(convocatoria, posicion);
    }

    @Override
    public Optional<Convocatoria> obtenerPorToken(String token) {
        return convocatoriaRepository.findByToken(token);
    }

    // ------------------ Tarea programada para expirar convocatorias ------------------
    @Override
    @Transactional
    @Scheduled(cron = "0 0 * * * *")
    public void expirarConvocatoriasVencidas() {
        List<Convocatoria> expiradas = convocatoriaRepository.findExpiredByEstado(EstadoConvocatoria.PENDIENTE, LocalDateTime.now());
        for (Convocatoria c : expiradas) {
            c.setEstado(EstadoConvocatoria.EXPIRADO);
            convocatoriaRepository.save(c);
            log.info("Convocatoria expirada: id={}, token={}", c.getId(), c.getToken());
        }
    }

    private String construirMensajeWhatsApp(String nombreJugador, String nombreLiga,
                                            Match encuentro, String token) {

        // Limpia la base URL solo para este uso (no modifica la variable de instancia)
        String cleanBaseUrl = (baseUrl != null) ? baseUrl.replaceAll("/+$", "") : "";

        String fecha = encuentro != null && encuentro.getFecha() != null ?
                encuentro.getFecha().toString() : "Por definir";
        String hora = encuentro != null && encuentro.getHoraInicio() != null ?
                encuentro.getHoraInicio().toString() : "Por definir";

        String urlInvitado = cleanBaseUrl + "/convocatoria/confirmar-accion?token=" + token + "&tipo=INVITADO";
        String urlMiembro = cleanBaseUrl + "/convocatoria/confirmar-accion?token=" + token + "&tipo=MIEMBRO";
        String urlCancelar = cleanBaseUrl + "/convocatoria/confirmar-accion?token=" + token + "&tipo=CANCELAR";

        return String.format(
                "⚽ *CONVOCATORIA Teams FC* ⚽\n\n" +
                        "¡Hola %s!\n\n" +
                        "Has sido convocado para un partido en la liga *%s*\n" +
                        "📅 Fecha: %s\n" +
                        "⏰ Hora: %s\n\n" +
                        "👉 *CONFIRMAR como INVITADO* (sin historial):\n%s\n\n" +
                        "👉 *CONFIRMAR como MIEMBRO* (con historial):\n%s\n\n" +
                        "❌ *CANCELAR asistencia*:\n%s\n\n" +
                        "_Esta convocatoria expira en 24 horas_\n" +
                        "📧 También revisa tu correo electrónico.",
                nombreJugador, nombreLiga, fecha, hora, urlInvitado, urlMiembro, urlCancelar
        );
    }
}