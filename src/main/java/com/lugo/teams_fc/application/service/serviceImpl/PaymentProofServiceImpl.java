package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.PaymentProofService;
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

/**
 * Service que implementa la lógica para la M2:
 * - subir comprobante (player)
 * - validar reglas (no subir si marcó "pagará después" o si ya está confirmado)
 * - reemplazar comprobante anterior (desactivar entidad + borrar archivo físico)
 * - guardar nuevo comprobante y actualizar flags de participation
 */
@Service
@RequiredArgsConstructor
public class PaymentProofServiceImpl implements PaymentProofService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProofServiceImpl.class);

    private final PaymentService paymentService; // service que contiene reglas/participation helpers
    private final FileStorageService fileStorageService; // responsable del almacenamiento físico
    private final PaymentProofJpaRepository paymentProofJpaRepository; // JPA repo para PaymentProofEntity
    private final ParticipationPlayerRepository participationPlayerRepository; // repo participación (por seguridad)

    /**
     * Subir comprobante: operación atómica desde la perspectiva del dominio.
     *
     * @param username username del jugador (sale del JWT)
     * @param matchId  id del encuentro
     * @param file     imagen multipart
     */
    @Override
    @Transactional
    public void uploadImmediatePayment(String username, Long matchId, MultipartFile file) {
        // 0) Validaciones rápidas de input
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Archivo de comprobante obligatorio.");
        }
        if (matchId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "matchId es obligatorio.");
        }

        // 1) Obtener la participación (lanza 404 si no existe) -- helper centralizado en PaymentService
        ParticipationPlayer pp = paymentService.getParticipationOrThrow(matchId, username);

        // 2) Validar reglas de negocio: no permitir upload si pagará después o ya confirmado
        //    (PaymentService lanza ResponseStatusException con códigos apropiados)
        paymentService.validateCanUploadProof(pp);

        // 3) Determinar playerId (asegurar que exista)
        if (pp.getJugador() == null || pp.getJugador().getId() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Participación inválida: jugador sin id.");
        }
        Long playerId = pp.getJugador().getId();

        // 4) Si existe un comprobante activo, desactivarlo y borrar el archivo físico asociado
        Optional<PaymentProofEntity> existingOpt =
                paymentProofJpaRepository.findByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);

        if (existingOpt.isPresent()) {
            PaymentProofEntity existing = existingOpt.get();
            // 4.a) intentar borrar archivo físico (no abortamos si el borrado falla; logueamos)
            try {
                boolean deleted = fileStorageService.borrarArchivo(existing.getImagePath());
                if (!deleted) {
                    log.warn("No se encontró/borro el archivo anterior: {}", existing.getImagePath());
                } else {
                    log.info("Archivo anterior borrado: {}", existing.getImagePath());
                }
            } catch (Exception ex) {
                // No abortamos: dejamos que el proceso continue y desactivamos el registro.
                log.error("Error borrando archivo anterior {} : {}", existing.getImagePath(), ex.getMessage());
            }

            // 4.b) desactivar la entidad anterior (soft-delete) y persistir el cambio
            existing.setActive(false);
            // nota: si tu entidad tiene campo deletedAt/createdAt, aquí podrías setear deletedAt = now()
            paymentProofJpaRepository.save(existing);
            log.info("Comprobante previo desactivado (match={}, player={}): id={}", matchId, playerId, existing.getId());
        }

        // 5) Guardar el nuevo archivo en storage de forma segura
        String nombreDeseado = "proof_match_" + matchId + "_player_" + playerId;
        final String rutaGuardada;
        try {
            // subcarpeta payments, nombre seguro con UUID añadido por FileStorageService
            rutaGuardada = fileStorageService.guardarArchivo(file, "payments", nombreDeseado);
        } catch (IOException e) {
            log.error("Error guardando nuevo comprobante para {}@match{}: {}", username, matchId, e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el comprobante: " + e.getMessage());
        }

        // 6) Crear y persistir la nueva entidad PaymentProofEntity (active = true)
        PaymentProofEntity newProof = PaymentProofEntity.builder()
                .matchId(matchId)
                .playerId(playerId)
                .imagePath(rutaGuardada)
                .uploadedAt(LocalDateTime.now())
                .active(true)
                .build();

        PaymentProofEntity saved = paymentProofJpaRepository.save(newProof);
        log.info("Nuevo comprobante creado: id={} path={} (match={}, player={})", saved.getId(), saved.getImagePath(), matchId, playerId);

        // 7) Actualizar flags de la participación: pagoInmediato=true, pagaraDespues=false, confirmadoPorAdmin=false
        //    Usamos helper centralizado en PaymentService para mantener la lógica en un solo lugar.
        paymentService.applyPaymentProofFlags(pp);

        // 8) Fin: todo listo. Admin visualizará la nueva imagen y podrá confirmar.
    }
}
