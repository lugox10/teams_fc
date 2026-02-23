package com.lugo.teams_fc.application.service.serviceImpl.storage;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PaymentStatsDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Service central de pagos (ya existentes). Aquí lo dejé consistente, con helpers para M2.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;

    public PaymentService(PlayerRepository playerRepository,
                          MatchRepository matchRepo,
                          ParticipationPlayerRepository participationRepo) {
        this.playerRepository = playerRepository;
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
    }

    /* ---------------------------
       Métodos públicos existentes (mejorados con logging)
       --------------------------- */

    @Transactional(readOnly = true)
    public MatchPaymentDTO getPaymentStatus(Long matchId) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        List<MatchPaymentDTO.PlayerPaymentDTO> jugadoresDTO = participaciones.stream()
                .map(this::mapParticipationToPlayerPaymentDTO)
                .collect(java.util.stream.Collectors.toList());

        MatchPaymentDTO dto = new MatchPaymentDTO();
        dto.setMatchId(matchId);
        dto.setQrPath(match.getQrPath());
        dto.setJugadores(jugadoresDTO);

        log.debug("getPaymentStatus: matchId={} jugadores={}", matchId, jugadoresDTO.size());
        return dto;
    }

    private MatchPaymentDTO.PlayerPaymentDTO mapParticipationToPlayerPaymentDTO(ParticipationPlayer p) {
        MatchPaymentDTO.PlayerPaymentDTO pago = new MatchPaymentDTO.PlayerPaymentDTO();

        if (p.getJugador() != null) {
            pago.setUserName(p.getJugador().getUserName());
            String nombre = (p.getJugador().getName() != null ? p.getJugador().getName() : "");
            String apellido = (p.getJugador().getLastName() != null ? p.getJugador().getLastName() : "");
            pago.setNombreCompleto((nombre + " " + apellido).trim());
        }

        pago.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        pago.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        pago.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

        ParticipationPlayerDTO ppDto = new ParticipationPlayerDTO();
        ppDto.setId(p.getId());
        ppDto.setPosicionDeJuego(p.getPosicionDeJuego());
        ppDto.setAsistenciaConfirmada(Boolean.TRUE.equals(p.isAsistenciaConfirmada()));
        ppDto.setCancelada(Boolean.TRUE.equals(p.isCancelada()));
        ppDto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
        ppDto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
        ppDto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));
        if (p.getEquipo() != null) {
            ppDto.setEquipoId(p.getEquipo().getId());
            ppDto.setEquipoNombre(p.getEquipo().getNombre());
        }
        ppDto.setGolesMarcados(p.getGolesMarcados());
        ppDto.setAsistencias(p.getAsistencias());

        pago.setParticipacion(ppDto);
        return pago;
    }

    @Transactional
    public void updateQr(Long matchId, String rutaQR) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));
        match.setQrPath(rutaQR);
        matchRepo.save(match);
        log.info("QR actualizado para match {} -> {}", matchId, rutaQR);
    }

    @Transactional
    public void updatePlayerPayment(Long matchId, String username, boolean pagoInmediato, boolean pagaraDespues, boolean confirmado) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setPagoInmediato(pagoInmediato);
        pp.setPagaraDespues(pagaraDespues);
        pp.setConfirmadoPorAdmin(confirmado);
        participationRepo.save(pp);
        log.info("updatePlayerPayment: {}@match{} -> pagoInmediato={}, pagaraDespues={}, confirmado={}",
                username, matchId, pagoInmediato, pagaraDespues, confirmado);
    }

    public boolean hayEncuentro(Long matchId) {
        return matchRepo.existsById(matchId);
    }

    @Transactional
    public void registrarPagoInmediato(String username, Long matchId) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setPagoInmediato(true);
        pp.setPagaraDespues(false);
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
        log.info("registrarPagoInmediato: {} en match {}", username, matchId);
    }

    @Transactional
    public void marcarPagaraDespues(String username, Long matchId) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setPagoInmediato(false);
        pp.setPagaraDespues(true);
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
        log.info("marcarPagaraDespues: {} en match {}", username, matchId);
    }

    @Transactional
    public void adminSetPagoInmediato(Long matchId, String username, boolean pagoInmediato) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setPagoInmediato(pagoInmediato);
        if (pagoInmediato) {
            pp.setPagaraDespues(false);
            pp.setConfirmadoPorAdmin(false);
        }
        participationRepo.save(pp);
        log.info("adminSetPagoInmediato: {} -> {} (match {})", username, pagoInmediato, matchId);
    }

    @Transactional
    public void adminSetPagaraDespues(Long matchId, String username, boolean pagaraDespues) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setPagaraDespues(pagaraDespues);
        if (pagaraDespues) {
            pp.setPagoInmediato(false);
            pp.setConfirmadoPorAdmin(false);
        }
        participationRepo.save(pp);
        log.info("adminSetPagaraDespues: {} -> {} (match {})", username, pagaraDespues, matchId);
    }

    @Transactional
    public void adminConfirmPayment(Long matchId, String username) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setConfirmadoPorAdmin(true);
        pp.setPagoInmediato(true);
        pp.setPagaraDespues(false);
        participationRepo.save(pp);
        log.info("adminConfirmPayment: {} confirmado en match {}", username, matchId);
    }

    @Transactional
    public void adminRevertConfirmPayment(Long matchId, String username) {
        ParticipationPlayer pp = getParticipationOrThrow(matchId, username);
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
        log.info("adminRevertConfirmPayment: {} revertido en match {}", username, matchId);
    }

    @Transactional(readOnly = true)
    public PaymentStatsDTO getPaymentStats(Long matchId) {
        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        long total = participaciones.size();
        long confirmadosAsistencia = participaciones.stream().filter(p -> Boolean.TRUE.equals(p.isAsistenciaConfirmada())).count();
        long confirmadosPago = participaciones.stream().filter(p -> Boolean.TRUE.equals(p.isConfirmadoPorAdmin())).count();
        long pagoInmediato = participaciones.stream().filter(p -> Boolean.TRUE.equals(p.isPagoInmediato())).count();
        long pagaraDespues = participaciones.stream().filter(p -> Boolean.TRUE.equals(p.isPagaraDespues())).count();
        long pagosMarcados = pagoInmediato + pagaraDespues;
        long pendientesConfirmacion = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isPagoInmediato()) && !Boolean.TRUE.equals(p.isConfirmadoPorAdmin())).count();
        long sinMarcar = participaciones.stream().filter(p -> !Boolean.TRUE.equals(p.isPagoInmediato()) && !Boolean.TRUE.equals(p.isPagaraDespues())).count();

        return PaymentStatsDTO.builder()
                .totalRegistrados(total)
                .confirmadosPorAsistencia(confirmadosAsistencia)
                .confirmadosPorPago(confirmadosPago)
                .pagoInmediato(pagoInmediato)
                .pagaraDespues(pagaraDespues)
                .pagosMarcados(pagosMarcados)
                .pendientesConfirmacion(pendientesConfirmacion)
                .sinMarcar(sinMarcar)
                .build();
    }

    @Transactional(readOnly = true)
    public List<MatchPaymentDTO.PlayerPaymentDTO> getConfirmedPlayersForMatch(Long matchId) {
        List<ParticipationPlayer> participacionesConfirmadas =
                participationRepo.findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(matchId);

        return participacionesConfirmadas.stream().map(this::mapParticipationToPlayerPaymentDTO).collect(java.util.stream.Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long countTotalPlayersApp() {
        try {
            return playerRepository.count();
        } catch (Exception ex) {
            log.warn("No se pudo contar total players app: {}", ex.getMessage());
            return 0L;
        }
    }

    /* ---------------------------
       Métodos helper para M2 (nuevos)
       --------------------------- */

    /**
     * Obtiene la participacion del player en el match; lanza 404 si no existe.
     */
    @Transactional(readOnly = true)
    public ParticipationPlayer getParticipationOrThrow(Long matchId, String username) {
        return participationRepo.findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
    }

    /**
     * Valida si el jugador puede subir comprobante:
     * - No puede si ya tiene confirmación admin
     * - No puede si marcó pagará después
     *
     * Lanza ResponseStatusException con 409/400 según el caso.
     */
    @Transactional(readOnly = true)
    public void validateCanUploadProof(ParticipationPlayer pp) {
        if (pp == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada");

        if (Boolean.TRUE.equals(pp.isConfirmadoPorAdmin())) {
            // ya confirmado por admin => bloqueo (409 Conflict)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pago ya confirmado por admin; no se permite subir comprobante.");
        }
        if (Boolean.TRUE.equals(pp.isPagaraDespues())) {
            // marcó pagar después => bloqueo de upload (400 Bad Request)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Marcaste 'pagarás después'. Cambia esa opción antes de subir comprobante.");
        }
    }

    /**
     * Aplica las banderas que corresponden cuando un comprobante es subido con éxito.
     * (pagoInmediato=true, pagaraDespues=false, confirmado=false)
     */
    @Transactional
    public void applyPaymentProofFlags(ParticipationPlayer pp) {
        if (pp == null) throw new IllegalArgumentException("participation null");
        pp.setPagoInmediato(true);
        pp.setPagaraDespues(false);
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
        log.info("applyPaymentProofFlags: participation {} updated (pagoInmediato=true)", pp.getId());
    }

}
