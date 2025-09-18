package com.lugo.teams_fc.application.service.serviceImpl.storage;

import com.lugo.teams_fc.application.dto.MatchPaymentDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.dto.PaymentStatsDTO;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final PlayerRepository playerRepository;//aqui lo ingrese para el conteo de todos los registrados a la app
    private final MatchRepository matchRepo;
    private final ParticipationPlayerRepository participationRepo;


    public PaymentService(PlayerRepository playerRepository, MatchRepository matchRepo, ParticipationPlayerRepository participationRepo) {
        this.playerRepository = playerRepository;
        this.matchRepo = matchRepo;
        this.participationRepo = participationRepo;
    }

    @Transactional(readOnly = true)
    public MatchPaymentDTO getPaymentStatus(Long matchId) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Encuentro no encontrado"));

        // Traemos TODAS las participaciones activas del encuentro
        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        // Mapeo: ParticipationPlayer -> MatchPaymentDTO.PlayerPaymentDTO (incluye ParticipationPlayerDTO)
        List<MatchPaymentDTO.PlayerPaymentDTO> jugadoresDTO = participaciones.stream()
                .map(p -> {
                    MatchPaymentDTO.PlayerPaymentDTO pago = new MatchPaymentDTO.PlayerPaymentDTO();

                    // User info (si existe)
                    if (p.getJugador() != null) {
                        pago.setUserName(p.getJugador().getUserName());
                        String nombre = (p.getJugador().getName() != null ? p.getJugador().getName() : "");
                        String apellido = (p.getJugador().getLastName() != null ? p.getJugador().getLastName() : "");
                        pago.setNombreCompleto((nombre + " " + apellido).trim());
                    }

                    // Flags de pago / confirmación (fuente: la propia participacion)
                    pago.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
                    pago.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
                    pago.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

                    // Construir ParticipationPlayerDTO mínimo (para que la vista tenga los datos)
                    ParticipationPlayerDTO ppDto = new ParticipationPlayerDTO();
                    ppDto.setId(p.getId());
                    ppDto.setPosicionDeJuego(p.getPosicionDeJuego()); // enum o String según tu DTO
                    ppDto.setAsistenciaConfirmada(Boolean.TRUE.equals(p.isAsistenciaConfirmada()));
                    ppDto.setCancelada(Boolean.TRUE.equals(p.isCancelada()));
                    ppDto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
                    ppDto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
                    ppDto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));
                    // equipo -> id y nombre (si existe)
                    if (p.getEquipo() != null) {
                        ppDto.setEquipoId(p.getEquipo().getId());
                        ppDto.setEquipoNombre(p.getEquipo().getNombre());
                    }
                    // goles/asistencias
                    ppDto.setGolesMarcados(p.getGolesMarcados());
                    ppDto.setAsistencias(p.getAsistencias());

                    // Asigna el DTO de participacion al PlayerPaymentDTO
                    pago.setParticipacion(ppDto);

                    return pago;
                })
                .collect(java.util.stream.Collectors.toList());

        MatchPaymentDTO dto = new MatchPaymentDTO();
        dto.setMatchId(matchId);
        dto.setQrPath(match.getQrPath());
        dto.setJugadores(jugadoresDTO);

        // LOG útil para debugging: primeros 10 jugadores con flags
        jugadoresDTO.stream().limit(10).forEach(p ->
                log.debug("PAYMENT DTO: user='{}' pagoInm={} pagaraDespues={} confirmadoPorAdmin={} participacionPresent={}",
                        p.getUserName(),
                        p.isPagoInmediato(),
                        p.isPagaraDespues(),
                        p.isConfirmadoPorAdmin(),
                        p.getParticipacion() != null)
        );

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

    @Transactional(readOnly = true)
    public PaymentStatsDTO getPaymentStats(Long matchId) {
        // Traer participaciones activas del encuentro
        List<ParticipationPlayer> participaciones =
                participationRepo.findByEncuentroIdAndCanceladaFalse(matchId);

        long total = participaciones.size();

        long confirmadosAsistencia = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isAsistenciaConfirmada()))
                .count();

        long confirmadosPago = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isConfirmadoPorAdmin()))
                .count();

        long pagoInmediato = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isPagoInmediato()))
                .count();

        long pagaraDespues = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isPagaraDespues()))
                .count();

        // Pagos marcados = inmediato + después (sin recalcular para evitar doble conteo)
        long pagosMarcados = pagoInmediato + pagaraDespues;

        // Pendientes = pago inmediato marcado pero todavía no confirmado
        long pendientesConfirmacion = participaciones.stream()
                .filter(p -> Boolean.TRUE.equals(p.isPagoInmediato())
                        && !Boolean.TRUE.equals(p.isConfirmadoPorAdmin()))
                .count();

        // Sin marcar = no seleccionó ni inmediato ni después
        long sinMarcar = participaciones.stream()
                .filter(p -> !Boolean.TRUE.equals(p.isPagoInmediato())
                        && !Boolean.TRUE.equals(p.isPagaraDespues()))
                .count();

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

    // dentro de PaymentService

    @Transactional(readOnly = true)
    public List<MatchPaymentDTO.PlayerPaymentDTO> getConfirmedPlayersForMatch(Long matchId) {
        // si añadiste el método en el repo, úsalo; si no, filtramos sobre findByEncuentroIdAndCanceladaFalse
        List<ParticipationPlayer> participacionesConfirmadas = participationRepo
                .findByEncuentroIdAndCanceladaFalseAndAsistenciaConfirmadaTrue(matchId);

        // si no existe el método anterior, fallback:
        // List<ParticipationPlayer> participacionesConfirmadas = participationRepo.findByEncuentroIdAndCanceladaFalse(matchId)
        //      .stream().filter(ParticipationPlayer::isAsistenciaConfirmada).collect(Collectors.toList());

        return participacionesConfirmadas.stream().map(p -> {
            MatchPaymentDTO.PlayerPaymentDTO pago = new MatchPaymentDTO.PlayerPaymentDTO();
            if (p.getJugador() != null) {
                pago.setUserName(p.getJugador().getUserName());
                pago.setNombreCompleto((p.getJugador().getName() == null ? "" : p.getJugador().getName())
                        + " " + (p.getJugador().getLastName() == null ? "" : p.getJugador().getLastName()));
            }
            pago.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
            pago.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
            pago.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));

            ParticipationPlayerDTO ppDto = new ParticipationPlayerDTO();
            ppDto.setId(p.getId());
            ppDto.setPosicionDeJuego(p.getPosicionDeJuego());
            ppDto.setAsistenciaConfirmada(Boolean.TRUE.equals(p.isAsistenciaConfirmada()));
            ppDto.setEquipoId(p.getEquipo() != null ? p.getEquipo().getId() : null);
            ppDto.setEquipoNombre(p.getEquipo() != null ? p.getEquipo().getNombre() : null);
            ppDto.setPagoInmediato(Boolean.TRUE.equals(p.isPagoInmediato()));
            ppDto.setPagaraDespues(Boolean.TRUE.equals(p.isPagaraDespues()));
            ppDto.setConfirmadoPorAdmin(Boolean.TRUE.equals(p.isConfirmadoPorAdmin()));
            ppDto.setGolesMarcados(p.getGolesMarcados());
            ppDto.setAsistencias(p.getAsistencias());
            pago.setParticipacion(ppDto);

            return pago;
        }).collect(java.util.stream.Collectors.toList());
    }

    // dentro de PaymentService (ya tienes playerRepository inyectado)
    @Transactional(readOnly = true)
    public long countTotalPlayersApp() {
        try {
            return playerRepository.count();
        } catch (Exception ex) {
            log.warn("No se pudo contar total players app: {}", ex.getMessage());
            return 0L;
        }
    }




}
