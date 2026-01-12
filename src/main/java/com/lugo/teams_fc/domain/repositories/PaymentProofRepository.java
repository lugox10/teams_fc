package com.lugo.teams_fc.domain.repositories;


import com.lugo.teams_fc.domain.model.PaymentProofEntity;

import java.util.Optional;

public interface PaymentProofRepository {

    Optional<PaymentProofEntity> findFirstByMatchIdAndPlayerIdAndActiveTrue(Long matchId, Long playerId);

    PaymentProofEntity save(PaymentProofEntity paymentProofEntity);
}
