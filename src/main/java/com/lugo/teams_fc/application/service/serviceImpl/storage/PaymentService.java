    package com.lugo.teams_fc.application.service.serviceImpl.storage;

    import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
    import com.lugo.teams_fc.domain.model.Match;
    import com.lugo.teams_fc.domain.model.ParticipationPlayer;
    import com.lugo.teams_fc.domain.repositories.MatchRepository;
    import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
    import org.springframework.http.HttpStatus;
    import org.springframework.stereotype.Service;
    import org.springframework.transaction.annotation.Transactional;
    import org.springframework.web.server.ResponseStatusException;

    import java.util.List;

    @Service
    public class PaymentService {

        private final MatchRepository matchRepo;
        private final ParticipationPlayerRepository participationRepo;

        public PaymentService(MatchRepository matchRepo, ParticipationPlayerRepository participationRepo) {
            this.matchRepo = matchRepo;
            this.participationRepo = participationRepo;
        }

        @Transactional (readOnly = true)
        public MatchPaymentDTO getPaymentStatus(Long matchId) {
            Match match = matchRepo.findById(matchId)
                    .orElseThrow(() -> new ResponseStatusException (HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

            List<ParticipationPlayer> jugadores = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

            List<MatchPaymentDTO.PlayerPaymentDTO> jugadoresDTO = jugadores.stream()
                    .map(p -> MatchPaymentDTO.PlayerPaymentDTO.builder()
                            .userName(p.getJugador().getUserName())
                            .nombreCompleto(p.getJugador().getName() + " " + p.getJugador().getLastName())
                            .pagoInmediato(p.isPagoInmediato())
                            .pagaraDespues(p.isPagaraDespues())
                            .confirmadoPorAdmin(p.isConfirmadoPorAdmin())
                            .build())
                    .toList();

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
            ParticipationPlayer pp = participationRepo.findByEncuentroIdAndJugador_UserName(matchId, username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
            pp.setPagoInmediato(pagoInmediato);
            pp.setPagaraDespues(pagaraDespues);
            pp.setConfirmadoPorAdmin(confirmado);
            participationRepo.save(pp);
        }

        public boolean hayEncuentro (Long matchId) {
            return matchRepo.existsById(matchId);
        }

        @Transactional
        public void registrarPagoInmediato(String username, Long matchId) {
            ParticipationPlayer pp = participationRepo.findByEncuentroIdAndJugador_UserName(matchId, username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
            pp.setPagoInmediato(true);
            pp.setPagaraDespues(false);
            // NO marcar confirmadoPorAdmin: admin verificará manualmente
            pp.setConfirmadoPorAdmin(false);
            participationRepo.save(pp);
        }



        @Transactional
        public void marcarPagaraDespues(String username, Long matchId) {
            ParticipationPlayer pp = participationRepo.findByEncuentroIdAndJugador_UserName(matchId, username)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participación no encontrada"));
            pp.setPagoInmediato(false);
            pp.setPagaraDespues(true);
            pp.setConfirmadoPorAdmin(false);
            participationRepo.save(pp);
        }
    }
