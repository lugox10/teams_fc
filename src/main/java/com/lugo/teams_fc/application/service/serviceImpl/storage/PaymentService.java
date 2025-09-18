package com.lugo.teams_fc.application.service.serviceImpl.storage;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;

    public PaymentService(MatchRepository matchRepo, ParticipationPlayerRepository participationRepo) {
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
    }

    @Transactional(readOnly = true)
    public MatchPaymentDTO getPaymentStatus(Long matchId) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        List<ParticipationPlayer> jugadores = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        List<MatchPaymentDTO.PlayerPaymentDTO> jugadoresDTO = jugadores.stream()
                .map(p -> {
                    MatchPaymentDTO.PlayerPaymentDTO pago = new MatchPaymentDTO.PlayerPaymentDTO();

                    if (p.getJugador() != null) {
                        pago.setUserName(p.getJugador().getUserName());
                        pago.setNombreCompleto(p.getJugador().getName() + " " + p.getJugador().getLastName());
                    }

                    // Establecer estados de pago basados en la participación
                    pago.setPagoInmediato(p.isPagoInmediato());
                    pago.setPagaraDespues(p.isPagaraDespues());
                    pago.setConfirmadoPorAdmin(p.isConfirmadoPorAdmin());

                    return pago;
                })
                .collect(java.util.stream.Collectors.toList());

        MatchPaymentDTO dto = new MatchPaymentDTO();
        dto.setMatchId(matchId);  // Cambiado de setEncuentroId a setMatchId
        dto.setQrPath(match.getQrPath());  // Agregado para incluir el QR si existe
        dto.setJugadores(jugadoresDTO);

        return dto;
    }


    @Transactional
    public void updateQr(Long matchId, String rutaQR) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));
        match.setQrPath(rutaQR);
        matchRepo.save(match);
    }

    @Transactional
    public void updatePlayerPayment(Long matchId, String username, boolean pagoInmediato, boolean pagaraDespues, boolean confirmado) {
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setPagoInmediato(pagoInmediato);
        pp.setPagaraDespues(pagaraDespues);
        pp.setConfirmadoPorAdmin(confirmado);
        participationRepo.save(pp);
    }

    public boolean hayEncuentro(Long matchId) {
        return matchRepo.existsById(matchId);
    }

    @Transactional
    public void registrarPagoInmediato(String username, Long matchId) {
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setPagoInmediato(true);
        pp.setPagaraDespues(false);
        // Admin debe confirmar manualmente
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
    }

    @Transactional
    public void marcarPagaraDespues(String username, Long matchId) {
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setPagoInmediato(false);
        pp.setPagaraDespues(true);
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
    }

    @Transactional
    public void adminSetPagoInmediato(Long matchId, String username, boolean pagoInmediato) {
        String uname = username == null ? null : username.trim();
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, uname)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setPagoInmediato(pagoInmediato);
        if (pagoInmediato) {
            pp.setPagaraDespues(false);
            pp.setConfirmadoPorAdmin(false); // hasta verificación bancaria
        }
        participationRepo.save(pp);
    }

    @Transactional
    public void adminSetPagaraDespues(Long matchId, String username, boolean pagaraDespues) {
        String uname = username == null ? null : username.trim();
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, uname)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setPagaraDespues(pagaraDespues);
        if (pagaraDespues) {
            pp.setPagoInmediato(false);
            pp.setConfirmadoPorAdmin(false);
        }
        participationRepo.save(pp);
    }

    @Transactional
    public void adminConfirmPayment(Long matchId, String username) {
        String uname = username == null ? null : username.trim();
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, uname)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setConfirmadoPorAdmin(true);
        pp.setPagoInmediato(true);
        pp.setPagaraDespues(false);
        participationRepo.save(pp);
    }

    @Transactional
    public void adminRevertConfirmPayment(Long matchId, String username) {
        String uname = username == null ? null : username.trim();
        ParticipationPlayer pp = participationRepo
                .findByEncuentroIdAndJugador_UserNameIgnoreCase(matchId, uname)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
        pp.setConfirmadoPorAdmin(false);
        participationRepo.save(pp);
    }



}
