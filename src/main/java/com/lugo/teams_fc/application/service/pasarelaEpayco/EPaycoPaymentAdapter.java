package com.lugo.teams_fc.application.service.pasarelaEpayco;


import com.lugo.teams_fc.application.service.pasarelaInterface.PaymentGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component("epaycoPaymentAdapter")
public class EPaycoPaymentAdapter implements PaymentGateway {

    @Value("${epayco.public.key}")
    private String publicKey;

    @Value("${epayco.private.key}")
    private String privateKey;

    @Value("${epayco.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + privateKey); // o como lo requiera ePayco
        return headers;
    }

    @Override
    public PaymentResponse createCustomer(PaymentRequest request) {
        String url = apiUrl + "/v1/customers";
        Map<String, Object> body = new HashMap<>();
        body.put("name", request.getCustomerName());
        body.put("email", request.getCustomerEmail());
        body.put("phone", ""); // opcional
        body.put("default_card", request.getPaymentMethodId()); // token de tarjeta

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, createHeaders());

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
            if (response.getStatusCode() == HttpStatus.OK || response.getStatusCode() == HttpStatus.CREATED) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                String customerId = (String) data.get("customerId");
                return PaymentResponse.builder()
                        .success(true)
                        .customerId(customerId)
                        .status("active")
                        .build();
            } else {
                return PaymentResponse.builder()
                        .success(false)
                        .message("Error creando cliente: " + response.getBody())
                        .build();
            }
        } catch (Exception e) {
            log.error("Error creating ePayco customer", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }

    @Override
    public PaymentResponse createSubscription(PaymentRequest request) {
        String url = apiUrl + "/v1/subscriptions";
        Map<String, Object> body = new HashMap<>();
        body.put("customer_id", request.getCustomerId());
        body.put("plan_id", request.getPlanId()); // ID del plan en ePayco
        body.put("token_card", request.getPaymentMethodId());
        body.put("doc_type", "CC"); // tipo de documento, opcional
        body.put("doc_number", ""); // número de documento, opcional
        body.put("ip", "0.0.0.0"); // IP del usuario
        body.put("metadata", request.getMetadata());

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, createHeaders());

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
            if (response.getStatusCode() == HttpStatus.OK || response.getStatusCode() == HttpStatus.CREATED) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                String subscriptionId = (String) data.get("_id");
                String status = (String) data.get("status");
                return PaymentResponse.builder()
                        .success(true)
                        .transactionId(subscriptionId)
                        .status(status)
                        .build();
            } else {
                return PaymentResponse.builder()
                        .success(false)
                        .message("Error creando suscripción: " + response.getBody())
                        .build();
            }
        } catch (Exception e) {
            log.error("Error creating ePayco subscription", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }

    @Override
    public PaymentResponse cancelSubscription(String subscriptionId) {
        String url = apiUrl + "/v1/subscriptions/" + subscriptionId;
        HttpEntity<?> entity = new HttpEntity<>(createHeaders());

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.DELETE, entity, Map.class);
            if (response.getStatusCode() == HttpStatus.OK) {
                return PaymentResponse.builder()
                        .success(true)
                        .transactionId(subscriptionId)
                        .status("canceled")
                        .build();
            } else {
                return PaymentResponse.builder()
                        .success(false)
                        .message("Error cancelando suscripción")
                        .build();
            }
        } catch (Exception e) {
            log.error("Error canceling ePayco subscription", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }
}