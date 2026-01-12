package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.PaymentProofEntity;
import com.lugo.teams_fc.domain.repositories.PaymentProofRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.PaymentProofJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Adapter mínimo que delega a JPA repository y expone entidades.
 * (Si prefieres dominio separado, adaptamos a domain objects).
 */
@Repository
@RequiredArgsConstructor
public class PaymentProofRepositoryAdapter implements PaymentProofRepository {

    private final PaymentProofJpaRepository jpaRepository;


    @Override
    public Optional<PaymentProofEntity> findFirstByMatchIdAndPlayerIdAndActiveTrue(Long matchId, Long playerId) {
        return jpaRepository.findFirstByMatchIdAndPlayerIdAndActiveTrue(matchId, playerId);
    }

    @Override
    public PaymentProofEntity save(PaymentProofEntity paymentProofEntity) {
        return jpaRepository.save(paymentProofEntity);
    }
}
