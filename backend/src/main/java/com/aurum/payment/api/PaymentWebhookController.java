package com.aurum.payment.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.payment.api.PaymentDtos.PaymentTransactionResponse;
import com.aurum.payment.service.PaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/public/payments/webhooks")
@RequiredArgsConstructor
@Tag(name = "Payment Webhooks", description = "Public webhooks for gateway payment notifications")
public class PaymentWebhookController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    @PostMapping("/{gateway}")
    @Operation(summary = "Ingest asynchronous webhook from payment gateway")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> handleWebhook(
            @PathVariable String gateway,
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String rzpSignature) {
        log.info("Received payment webhook from gateway: {}", gateway);
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String orderId = root.has("orderId") ? root.path("orderId").asText() : root.path("order_id").asText();
            String paymentId = root.has("paymentId") ? root.path("paymentId").asText() : root.path("payment_id").asText();
            String status = root.has("status") ? root.path("status").asText() : "SUCCESS";
            String rrn = root.has("rrn") ? root.path("rrn").asText() : null;

            PaymentTransactionResponse res = paymentService.handleWebhook(gateway, orderId, paymentId, status, rrn);
            return ResponseEntity.ok(ApiResponse.ok(res));
        } catch (Exception e) {
            log.error("Error processing gateway webhook", e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
