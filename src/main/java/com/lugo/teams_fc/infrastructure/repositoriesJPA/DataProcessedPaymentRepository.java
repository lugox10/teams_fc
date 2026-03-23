package com.lugo.teams_fc.infrastructure.repositoriesJPA;

import com.lugo.teams_fc.domain.model.ProcessedPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DataProcessedPaymentRepository extends JpaRepository<ProcessedPayment, Long> {
    Optional<ProcessedPayment> findByTransactionId(String transactionId);
}