package com.lugo.teams_fc.application.service.pasarelaInterface;

import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentRequest;
import com.lugo.teams_fc.application.service.pasarelaEpayco.PaymentResponse;

public interface PaymentGateway {
    PaymentResponse createCustomer(PaymentRequest request);
    PaymentResponse createSubscription(PaymentRequest request);
    PaymentResponse cancelSubscription(String subscriptionId);
    // Podemos agregar más métodos según necesidad: updateSubscription, etc.
}