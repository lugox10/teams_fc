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
                    ParticipationPlayerDTO partDto = new ParticipationPlayerDTO();
                    partDto.setId(p.getId());
                    if (p.getJugador() != null) {
                        partDto.setJugadorId(p.getJugador().getId());
                        partDto.setNombreJugador(p.getJugador().getName() + " " + p.getJugador().getLastName());
                        partDto.setUserName(p.getJugador().getUserName());
                    }
                    partDto.setEncuentroId(match.getId());
                    partDto.setJornada(match.getJornada());
                    partDto.setFecha(match.getFecha() != null ? match.getFecha().toString() : null);
                    partDto.setPosicionDeJuego(p.getPosicionDeJuego());
                    partDto.setAsistenciaConfirmada(p.isAsistenciaConfirmada());
                    partDto.setFueArquero(p.isFueArquero());
                    partDto.setGolesMarcados(p.getGolesMarcados());
                    partDto.setAsistencias(p.getAsistencias());
                    partDto.setNombreEquipo(p.getEquipo() != null ? p.getEquipo().getNombre() : null);
                    partDto.setCancelada(p.isCancelada());

                    MatchPaymentDTO.PlayerPaymentDTO dto = MatchPaymentDTO.PlayerPaymentDTO.builder()
                            .userName(p.getJugador() != null ? p.getJugador().getUserName() : null)
                            .nombreCompleto(p.getJugador() != null ? p.getJugador().getName() + " " + p.getJugador().getLastName() : null)
                            .pagoInmediato(p.isPagoInmediato())
                            .pagaraDespues(p.isPagaraDespues())
                            .confirmadoPorAdmin(p.isConfirmadoPorAdmin())
                            .participacion(partDto)
                            .build();
                    return dto;
                })
                .toList();

        jugadoresDTO.forEach(d ->
                log.debug("DTO PLAYER: user={} pagoInmediato={} pagaraDespues={} confirmadoPorAdmin={}",
                        d.getUserName(), d.isPagoInmediato(), d.isPagaraDespues(), d.isConfirmadoPorAdmin())
        );

        return MatchPaymentDTO.builder()
                .matchId(match.getId())
                .qrPath(match.getQrPath())
                .jugadores(jugadoresDTO)
                .build();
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
