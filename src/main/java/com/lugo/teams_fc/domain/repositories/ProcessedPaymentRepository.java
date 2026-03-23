package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.ProcessedPayment;
import java.util.Optional;

public interface ProcessedPaymentRepository {
    ProcessedPayment save(ProcessedPayment payment);
    Optional<ProcessedPayment> findByTransactionId(String transactionId);
}