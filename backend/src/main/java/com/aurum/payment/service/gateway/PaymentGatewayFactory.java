package com.aurum.payment.service.gateway;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class PaymentGatewayFactory {

    private final MockPaymentGateway mockGateway;
    private final RazorpayPaymentGateway razorpayGateway;

    public PaymentGateway getGateway(String gatewayName) {
        if ("RAZORPAY".equalsIgnoreCase(gatewayName)) {
            return razorpayGateway;
        }
        // Defaults to ₹0 cost MOCK in dev & test
        return mockGateway;
    }
}
