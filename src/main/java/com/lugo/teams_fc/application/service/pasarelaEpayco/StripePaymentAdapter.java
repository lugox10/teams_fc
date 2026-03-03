package com.lugo.teams_fc.application.service.pasarelaEpayco;


import com.lugo.teams_fc.application.service.pasarelaInterface.PaymentGateway;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.Subscription;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.SubscriptionCreateParams;
import com.stripe.param.SubscriptionUpdateParams;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component("stripePaymentAdapter")
public class StripePaymentAdapter implements PaymentGateway {

    @Value("${stripe.api.key}")
    private String apiKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = apiKey;
    }

    @Override
    public PaymentResponse createCustomer(PaymentRequest request) {
        try {
            CustomerCreateParams params = CustomerCreateParams.builder()
                    .setEmail(request.getCustomerEmail())
                    .setName(request.getCustomerName())
                    .setPaymentMethod(request.getPaymentMethodId())
                    .setInvoiceSettings(CustomerCreateParams.InvoiceSettings.builder()
                            .setDefaultPaymentMethod(request.getPaymentMethodId())
                            .build())
                    .putAllMetadata(request.getMetadata())
                    .build();

            Customer customer = Customer.create(params);

            return PaymentResponse.builder()
                    .success(true)
                    .customerId(customer.getId())
                    .status("active")
                    .build();
        } catch (StripeException e) {
            log.error("Error creating Stripe customer", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }

    @Override
    public PaymentResponse createSubscription(PaymentRequest request) {
        try {
            SubscriptionCreateParams params = SubscriptionCreateParams.builder()
                    .setCustomer(request.getCustomerId())
                    .addItem(SubscriptionCreateParams.Item.builder()
                            .setPrice(request.getPlanId()) // priceId en Stripe
                            .build())
                    .setDefaultPaymentMethod(request.getPaymentMethodId())
                    .setPaymentBehavior(SubscriptionCreateParams.PaymentBehavior.DEFAULT_INCOMPLETE)
                    .putAllMetadata(request.getMetadata())
                    .build();

            Subscription subscription = Subscription.create(params);

            return PaymentResponse.builder()
                    .success(true)
                    .transactionId(subscription.getId())
                    .status(subscription.getStatus())
                    .build();
        } catch (StripeException e) {
            log.error("Error creating Stripe subscription", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }

    @Override
    public PaymentResponse cancelSubscription(String subscriptionId) {
        try {
            Subscription subscription = Subscription.retrieve(subscriptionId);
            Subscription canceled = subscription.cancel();

            return PaymentResponse.builder()
                    .success(true)
                    .transactionId(canceled.getId())
                    .status(canceled.getStatus())
                    .build();
        } catch (StripeException e) {
            log.error("Error canceling Stripe subscription", e);
            return PaymentResponse.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build();
        }
    }
}