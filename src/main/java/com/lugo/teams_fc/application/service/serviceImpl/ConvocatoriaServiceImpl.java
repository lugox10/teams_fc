package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.ConvocatoriaRequestDTO;
import com.lugo.teams_fc.application.service.services.ConvocatoriaService;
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
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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
    private final PlayerMarketProfileRepository playerMarketProfileRepository; // NUEVO
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.base-url}")
    private String baseUrl;

    private static final long EXPIRACION_HORAS = 24;

    @Override
    @Transactional
    public Convocatoria crearConvocatoria(ConvocatoriaRequestDTO request, Long adminId, Long ligaId) {
        Player admin = playerRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Admin no encontrado"));
        Player jugador = playerRepository.findById(request.getJugadorId())
                .orElseThrow(() -> new RuntimeException("Jugador no encontrado"));
        League liga = leagueRepository.findById(ligaId)
                .orElseThrow(() -> new RuntimeException("Liga no encontrada"));

        // Validar que el admin sea realmente admin de esta liga
        boolean esAdmin = userLeagueRepository.existsByPlayerIdAndLeagueIdAndRole(adminId, ligaId, "ADMIN");
        if (!esAdmin) {
            throw new RuntimeException("No tienes permisos para convocar en esta liga");
        }

        // Validar que el jugador acepta invitaciones (usando su perfil de mercado)
        var perfilOpt = playerMarketProfileRepository.findByPlayerId(jugador.getId());
        if (perfilOpt.isEmpty() || !perfilOpt.get().isAcceptsInvitations()) {
            throw new RuntimeException("Este jugador no acepta invitaciones");
        }

        // Determinar encuentro (si no se especifica, buscar el encuentro ACTUAL de la liga)
        Match encuentro = null;
        if (request.getEncuentroId() != null) {
            encuentro = encuentroRepository.findById(request.getEncuentroId())
                    .orElseThrow(() -> new RuntimeException("Encuentro no encontrado"));
        } else {
            List<Match> matches = encuentroRepository.findByLeagueIdAndEstado(ligaId, EstadoEncuentro.ACTUAL);
            if (!matches.isEmpty()) {
                encuentro = matches.get(0);
            }
        }

        // Generar token único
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
                .equipoAsignado(request.getEquipoAsignado() != null ? Equipo.valueOf(request.getEquipoAsignado()) : null)
                .mensajePersonalizado(request.getMensajePersonalizado())
                .build();

        Convocatoria saved = convocatoriaRepository.save(convocatoria);

        // Enviar email
        enviarEmailConvocatoria(jugador, liga, encuentro, token, request.getMensajePersonalizado());

        return saved;
    }

    private void enviarEmailConvocatoria(Player jugador, League liga, Match encuentro, String token, String mensajePersonalizado) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(jugador.getPersonalData().getEmail());
            helper.setSubject("⚽ Has sido convocado para un partido - Teams FC");

            Context context = new Context();
            context.setVariable("jugadorNombre", jugador.getName() + " " + (jugador.getLastName() != null ? jugador.getLastName() : ""));
            context.setVariable("ligaNombre", liga.getName());
            context.setVariable("encuentro", encuentro);
            context.setVariable("mensajePersonalizado", mensajePersonalizado);
            context.setVariable("urlRespuesta", baseUrl + "/convocatoria/respuesta?token=" + token);

            String htmlContent = templateEngine.process("mail/convocatoria-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Email de convocatoria enviado a {}", jugador.getPersonalData().getEmail());
        } catch (MessagingException e) {
            log.error("Error al enviar email de convocatoria: {}", e.getMessage());
            throw new RuntimeException("No se pudo enviar el email de convocatoria");
        }
    }

    @Override
    @Transactional
    public void responderConvocatoria(String token, String accion) {
        Convocatoria convocatoria = convocatoriaRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token inválido o expirado"));

        if (convocatoria.getEstado() != EstadoConvocatoria.PENDIENTE) {
            throw new RuntimeException("Esta convocatoria ya fue respondida o cancelada");
        }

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
                crearParticipacionInvitado(convocatoria);
                break;
            case "MIEMBRO":
                convocatoria.setEstado(EstadoConvocatoria.ACEPTADO_MIEMBRO);
                convocatoriaRepository.save(convocatoria);
                // Redirigir a registro/login con token (se maneja desde el controlador)
                break;
            case "CANCELAR":
                convocatoria.setEstado(EstadoConvocatoria.CANCELADO);
                convocatoriaRepository.save(convocatoria);
                break;
            default:
                throw new RuntimeException("Acción no válida");
        }
    }

    private void crearParticipacionInvitado(Convocatoria convocatoria) {
        if (convocatoria.getEncuentro() == null) {
            throw new RuntimeException("No hay encuentro asociado a esta convocatoria");
        }

        // Buscar equipo (si asignado, o asignar automáticamente)
        Team equipo = null;
        if (convocatoria.getEquipoAsignado() != null) {
            if (convocatoria.getEquipoAsignado() == Equipo.A) {
                equipo = convocatoria.getEncuentro().getEquipoA();
            } else {
                equipo = convocatoria.getEncuentro().getEquipoB();
            }
        }
        // Si no se asignó equipo, buscar el que tenga menos jugadores
        if (equipo == null) {
            int sizeA = convocatoria.getEncuentro().getEquipoA() != null ?
                    convocatoria.getEncuentro().getEquipoA().getParticipaciones().size() : 0;
            int sizeB = convocatoria.getEncuentro().getEquipoB() != null ?
                    convocatoria.getEncuentro().getEquipoB().getParticipaciones().size() : 0;
            if (sizeA <= sizeB) {
                equipo = convocatoria.getEncuentro().getEquipoA();
            } else {
                equipo = convocatoria.getEncuentro().getEquipoB();
            }
        }

        if (equipo == null) {
            throw new RuntimeException("No hay equipos configurados para este encuentro");
        }

        ParticipationPlayer participacion = ParticipationPlayer.builder()
                .jugador(convocatoria.getJugador())
                .encuentro(convocatoria.getEncuentro())
                .equipo(equipo)
                .asistenciaConfirmada(true)
                .cancelada(false)
                .esInvitado(true)
                .leagueId(convocatoria.getLiga().getId())
                .pagoInmediato(false)
                .pagaraDespues(false)
                .confirmadoPorAdmin(false)
                .build();

        participationRepository.save(participacion);
    }

    @Override
    @Transactional
    @Scheduled(cron = "0 0 * * * *") // Cada hora
    public void expirarConvocatoriasVencidas() {
        List<Convocatoria> expiradas = convocatoriaRepository.findExpiredByEstado(EstadoConvocatoria.PENDIENTE, LocalDateTime.now());
        for (Convocatoria c : expiradas) {
            c.setEstado(EstadoConvocatoria.EXPIRADO);
            convocatoriaRepository.save(c);
            log.info("Convocatoria expirada: id={}, token={}", c.getId(), c.getToken());
        }
    }
}