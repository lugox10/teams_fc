package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.PaymentHistory;

import java.util.List;
import java.util.Optional;

public interface PaymentHistoryRepository {
    PaymentHistory save(PaymentHistory paymentHistory);
    Optional<PaymentHistory> findById(Long id);
    List<PaymentHistory> findAll();
    void deleteById(Long id);

    // Métodos específicos
    List<PaymentHistory> findBySubscriptionId(Long subscriptionId);
    Optional<PaymentHistory> findByStripePaymentIntentId(String stripePaymentIntentId);
}