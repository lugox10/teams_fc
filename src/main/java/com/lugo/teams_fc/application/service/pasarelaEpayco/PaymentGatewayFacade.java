package com.lugo.teams_fc.application.service.pasarelaEpayco;

import com.lugo.teams_fc.application.service.pasarelaInterface.PaymentGateway;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PaymentGatewayFacade {

    private final Map<String, PaymentGateway> gateways;

    public PaymentGatewayFacade(List<PaymentGateway> gatewayList) {
        gateways = gatewayList.stream()
                .collect(Collectors.toMap(
                        gateway -> gateway.getClass().getSimpleName().replace("PaymentAdapter", "").toLowerCase(),
                        Function.identity()
                ));
    }

    public PaymentResponse createCustomer(PaymentRequest request, String gatewayName) {
        PaymentGateway gateway = gateways.get(gatewayName);
        if (gateway == null) {
            throw new IllegalArgumentException("Gateway no soportado: " + gatewayName);
        }
        return gateway.createCustomer(request);
    }

    public PaymentResponse createSubscription(PaymentRequest request, String gatewayName) {
        PaymentGateway gateway = gateways.get(gatewayName);
        if (gateway == null) {
            throw new IllegalArgumentException("Gateway no soportado: " + gatewayName);
        }
        return gateway.createSubscription(request);
    }

    public PaymentResponse cancelSubscription(String subscriptionId, String gatewayName) {
        PaymentGateway gateway = gateways.get(gatewayName);
        if (gateway == null) {
            throw new IllegalArgumentException("Gateway no soportado: " + gatewayName);
        }
        return gateway.cancelSubscription(subscriptionId);
    }
}