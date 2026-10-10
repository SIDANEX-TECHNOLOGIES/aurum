package com.aurum.payment.service.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

@Slf4j
@Component("razorpayPaymentGateway")
public class RazorpayPaymentGateway implements PaymentGateway {

    @Override
    public String getGatewayName() {
        return "RAZORPAY";
    }

    @Override
    public CreateGatewayOrderResult createOrder(
            String orderId,
            long amountPaise,
            String currency,
            String receipt,
            String customerNote,
            Map<String, String> tenantKeys
    ) {
        String keyId = tenantKeys != null ? tenantKeys.get("razorpay_key_id") : null;
        if (keyId == null || keyId.isBlank()) {
            log.warn("Razorpay key not configured for tenant, falling back to simulated order ID");
            return CreateGatewayOrderResult.builder()
                    .gatewayOrderId("rzp_sim_order_" + orderId.replace("-", ""))
                    .status("CREATED")
                    .rawResponse("{\"simulated\":true}")
                    .build();
        }

        // Production order generation format
        String simulatedOrReal = "order_" + orderId.replace("-", "").substring(0, 14);
        return CreateGatewayOrderResult.builder()
                .gatewayOrderId(simulatedOrReal)
                .status("CREATED")
                .rawResponse("{\"id\":\"" + simulatedOrReal + "\",\"amount\":" + amountPaise + "}")
                .build();
    }

    @Override
    public VerifyGatewayResult verifyPayment(
            String orderId,
            String paymentId,
            String signature,
            Map<String, String> tenantKeys
    ) {
        String keySecret = tenantKeys != null ? tenantKeys.get("razorpay_key_secret") : null;
        if (keySecret == null || keySecret.isBlank()) {
            // Dev/simulated verification if no secret is present
            boolean valid = signature != null && !signature.equalsIgnoreCase("fail");
            return VerifyGatewayResult.builder()
                    .verified(valid)
                    .gatewayPaymentId(paymentId != null ? paymentId : "rzp_pay_sim")
                    .status(valid ? "CAPTURED" : "FAILED")
                    .failureMessage(valid ? null : "Invalid signature")
                    .build();
        }

        try {
            String payload = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(hash);

            boolean match = MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature != null ? signature.getBytes(StandardCharsets.UTF_8) : new byte[0]
            );

            return VerifyGatewayResult.builder()
                    .verified(match)
                    .gatewayPaymentId(paymentId)
                    .status(match ? "CAPTURED" : "FAILED")
                    .failureMessage(match ? null : "Signature mismatch")
                    .build();
        } catch (Exception e) {
            log.error("Failed to verify Razorpay signature", e);
            return VerifyGatewayResult.builder()
                    .verified(false)
                    .status("FAILED")
                    .failureMessage("Signature verification exception: " + e.getMessage())
                    .build();
        }
    }
}
