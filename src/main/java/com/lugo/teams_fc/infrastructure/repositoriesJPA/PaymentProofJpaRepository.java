package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.PaymentProofEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentProofJpaRepository extends JpaRepository<PaymentProofEntity, Long> {

    Optional<PaymentProofEntity> findByMatchIdAndPlayerIdAndActiveTrue(Long matchId, Long playerId);

    Optional<PaymentProofEntity> findFirstByMatchIdAndPlayerIdAndActiveTrue(Long matchId, Long playerId);


    // NUEVO: filtrar por liga
    List<PaymentProofEntity> findByLeagueId(Long leagueId);


    Optional<PaymentProofEntity> findFirstByPlayerIdAndActiveTrue(Long playerId);
}
