package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.domain.model.PaymentHistory;
import com.lugo.teams_fc.domain.repositories.PaymentHistoryRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataPaymentHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JpaPaymentHistoryRepository implements PaymentHistoryRepository {

    private final DataPaymentHistoryRepository dataRepo;

    @Override
    public PaymentHistory save(PaymentHistory paymentHistory) {
        return dataRepo.save(paymentHistory);
    }

    @Override
    public Optional<PaymentHistory> findById(Long id) {
        return dataRepo.findById(id);
    }

    @Override
    public List<PaymentHistory> findAll() {
        return dataRepo.findAll();
    }

    @Override
    public void deleteById(Long id) {
        dataRepo.deleteById(id);
    }

    @Override
    public List<PaymentHistory> findBySubscriptionId(Long subscriptionId) {
        return dataRepo.findBySubscriptionId(subscriptionId);
    }

    @Override
    public Optional<PaymentHistory> findByStripePaymentIntentId(String stripePaymentIntentId) {
        return dataRepo.findByStripePaymentIntentId(stripePaymentIntentId);
    }
}