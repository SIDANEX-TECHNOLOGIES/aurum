package com.aurum.payment.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.payment.api.PaymentDtos.*;
import com.aurum.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments & Reconciliation", description = "Payment gateway adapters, dynamic UPI QR, thermal receipts, and auto-reconciliation")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders")
    @Operation(summary = "Create a payment order with dynamic UPI QR & deep links")
    public ResponseEntity<ApiResponse<PaymentOrderResponse>> createOrder(
            @Valid @RequestBody CreatePaymentOrderRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        PaymentOrderResponse response = paymentService.createPaymentOrder(req, actorId, "STAFF");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify gateway payment and automatically record instalment in ledger")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        PaymentTransactionResponse response = paymentService.verifyAndCompletePayment(req, actorId, "STAFF");
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/transactions")
    @Operation(summary = "Search and paginate payment transactions")
    public ResponseEntity<ApiResponse<PageResponse<PaymentTransactionResponse>>> searchTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<PaymentTransactionResponse> result = paymentService.searchTransactions(
                status, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/transactions/{id}")
    @Operation(summary = "Get payment transaction details by ID")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getTransactionById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getTransactionById(id)));
    }

    @GetMapping(value = "/transactions/{id}/receipt/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download official PDF payment tax receipt")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable UUID id) {
        PaymentTransactionResponse tx = paymentService.getTransactionById(id);
        byte[] pdfBytes = paymentService.getReceiptPdfBytes(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "receipt-" + tx.getReceiptNumber() + ".pdf");
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/transactions/{id}/receipt/thermal")
    @Operation(summary = "Get ESC/POS thermal printer byte sequence (2-inch / 3-inch)")
    public ResponseEntity<ApiResponse<ThermalReceiptResponse>> getThermalReceipt(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "58") int paperWidthMm) {
        ThermalReceiptResponse response = paymentService.getThermalReceipt(id, paperWidthMm);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/transactions/{id}/reconcile")
    @Operation(summary = "Staff manual reconciliation of discrepancy")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> manualReconcile(
            @PathVariable UUID id,
            @Valid @RequestBody ManualReconcileRequest req,
            Authentication auth) {
        UUID staffId = auth != null ? UUID.fromString(auth.getName()) : null;
        PaymentTransactionResponse response = paymentService.manualReconcile(id, req, staffId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/customer/{customerId}/transactions")
    @Operation(summary = "Get transaction history for a customer")
    public ResponseEntity<ApiResponse<List<PaymentTransactionResponse>>> getCustomerTransactions(
            @PathVariable UUID customerId) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getTransactionsByCustomerId(customerId)));
    }

    // --- Customer App Self-Service Payment Endpoints ---

    @PostMapping("/my-payments/order")
    @Operation(summary = "Customer create self-service payment order for their chit instalment")
    public ResponseEntity<ApiResponse<PaymentOrderResponse>> customerCreateOrder(
            @Valid @RequestBody CreatePaymentOrderRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        req.setCustomerId(customerId);
        PaymentOrderResponse response = paymentService.createPaymentOrder(req, customerId, "CUSTOMER");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping("/my-payments/verify")
    @Operation(summary = "Customer complete payment from mobile UPI app")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> customerVerifyPayment(
            @Valid @RequestBody VerifyPaymentRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        PaymentTransactionResponse response = paymentService.verifyAndCompletePayment(req, customerId, "CUSTOMER");
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
