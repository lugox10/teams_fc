package com.lugo.teams_fc.application.service.pasarelaEpayco;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentResponse {
    private boolean success;
    private String transactionId; // ID de la suscripción o pago en la pasarela
    private String customerId; // ID del cliente en la pasarela
    private String status; // active, trialing, etc.
    private String message; // mensaje de error si falla
}