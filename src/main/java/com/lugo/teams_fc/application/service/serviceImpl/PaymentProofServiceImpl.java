package com.lugo.teams_fc.application.service.serviceImpl;


import com.lugo.teams_fc.application.service.PaymentProofService;
import com.lugo.teams_fc.application.service.serviceImpl.league.ActiveLeagueService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.FileStorageService;
import com.lugo.teams_fc.application.service.serviceImpl.storage.PaymentService;
import com.lugo.teams_fc.domain.model.PaymentProofEntity;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.PaymentProofJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentProofServiceImpl implements PaymentProofService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProofServiceImpl.class);

    private final PaymentService paymentService;
    private final FileStorageService fileStorageService;
    private final PaymentProofJpaRepository paymentProofJpaRepository;
    private final ParticipationPlayerRepository participationPlayerRepository;
    private final ActiveLeagueService activeLeagueService;

    @Override
    @Transactional
    public void uploadImmediatePayment(String username, Long matchId, MultipartFile file) {
        // Validaciones de entrada
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Archivo de comprobante obligatorio.");
        }
        if (matchId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "matchId es obligatorio.");
        }

        // Obtener la participación (el método de PaymentService debería verificar que el match pertenezca a la liga activa)
        ParticipationPlayer pp = paymentService.getParticipationOrThrow(matchId, username);

        // Verificar adicionalmente que la liga de la participación coincida con la liga activa (por si acaso)
        Long leagueId = activeLeagueService.getCurrentLeagueId();
        if (!pp.getLeagueId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El encuentro no pertenece a tu liga activa.");
        }

        // Validar reglas de negocio (pago inmediato, etc.)
        paymentService.validateCanUploadProof(pp);

        Long playerId = pp.getJugador().getId();
        if (playerId == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Participación inválida: jugador sin id.");
        }

        // Desactivar comprobante anterior si existe (y borrar archivo)
        Optional<PaymentProofEntity> existingOpt =
                paymentProofJpaRepository.findByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);

        if (existingOpt.isPresent()) {
            PaymentProofEntity existing = existingOpt.get();
            try {
                boolean deleted = fileStorageService.borrarArchivo(existing.getImagePath());
                if (!deleted) {
                    log.warn("No se encontró/borró el archivo anterior: {}", existing.getImagePath());
                } else {
                    log.info("Archivo anterior borrado: {}", existing.getImagePath());
                }
            } catch (Exception ex) {
                log.error("Error borrando archivo anterior {} : {}", existing.getImagePath(), ex.getMessage());
            }
            existing.setActive(false);
            paymentProofJpaRepository.save(existing);
            log.info("Comprobante previo desactivado (match={}, player={}): id={}", matchId, playerId, existing.getId());
        }

        // Guardar nuevo archivo
        String nombreDeseado = "proof_match_" + matchId + "_player_" + playerId;
        final String rutaGuardada;
        try {
            rutaGuardada = fileStorageService.guardarArchivo(file, leagueId, "payments", nombreDeseado);
        } catch (IOException e) {
            log.error("Error guardando nuevo comprobante para {}@match{}: {}", username, matchId, e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar el comprobante: " + e.getMessage());
        }

        // Crear nueva entidad con leagueId
        PaymentProofEntity newProof = PaymentProofEntity.builder()
                .matchId(matchId)
                .playerId(playerId)
                .leagueId(leagueId)   // ← NUEVO: asignar liga activa
                .imagePath(rutaGuardada)
                .uploadedAt(LocalDateTime.now())
                .active(true)
                .build();

        PaymentProofEntity saved = paymentProofJpaRepository.save(newProof);
        log.info("Nuevo comprobante creado: id={} path={} (match={}, player={}, league={})",
                saved.getId(), saved.getImagePath(), matchId, playerId, leagueId);

        // Actualizar flags de la participación
        paymentService.applyPaymentProofFlags(pp);
    }
}