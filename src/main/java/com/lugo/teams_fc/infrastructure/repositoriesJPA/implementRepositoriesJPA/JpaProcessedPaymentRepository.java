package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.ProcessedPayment;
import com.lugo.teams_fc.domain.repositories.ProcessedPaymentRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataProcessedPaymentRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class JpaProcessedPaymentRepository implements ProcessedPaymentRepository {

    private final DataProcessedPaymentRepository dataRepo;

    public JpaProcessedPaymentRepository(DataProcessedPaymentRepository dataRepo) {
        this.dataRepo = dataRepo;
    }

    @Override
    public ProcessedPayment save(ProcessedPayment payment) {
        return dataRepo.save(payment);
    }

    @Override
    public Optional<ProcessedPayment> findByTransactionId(String transactionId) {
        return dataRepo.findByTransactionId(transactionId);
    }
}