package com.lugo.teams_fc.application.service.pasarelaEpayco;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class PaymentRequest {
    private String customerId;
    private String customerEmail;
    private String customerName;
    private String paymentMethodId; // token de tarjeta, ID de método de pago
    private String planId; // identificador del plan en la pasarela
    private BigDecimal amount;
    private String currency;
    private Map<String, String> metadata; // para guardar leagueId, subscriptionId, etc.
}