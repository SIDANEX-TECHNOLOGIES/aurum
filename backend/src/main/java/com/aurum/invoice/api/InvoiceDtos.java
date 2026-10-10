package com.aurum.invoice.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class InvoiceDtos {

    @Builder
    public record CreateInvoiceRequest(
            UUID branchId,
            UUID customerId,
            @NotBlank String customerName,
            @NotBlank String customerPhone,
            String customerAddress,
            String customerStateCode, // Default '33' (TN)
            String customerGstin,
            @NotEmpty List<CreateInvoiceItemRequest> items,
            List<CreateOldGoldExchangeRequest> oldGoldItems,
            String redemptionVoucherCode,
            Long discountPaise,
            Long loyaltyDiscountPaise,
            List<CreateInvoicePaymentRequest> payments
    ) {}

    @Builder
    public record CreateInvoiceItemRequest(
            UUID stockItemId,
            String tagNo,
            String itemDescription,
            String hsnCode,
            String metal,
            String purity,
            BigDecimal grossWeightGrams,
            BigDecimal netWeightGrams,
            Long ratePaisePerGram,
            Long makingChargePaise,
            Long stonePricePaise
    ) {}

    @Builder
    public record CreateOldGoldExchangeRequest(
            String itemDescription,
            BigDecimal grossWeightGrams,
            String purityAssessed,
            BigDecimal meltingLossPercent,
            BigDecimal netPureWeightGrams,
            Long buyRatePaisePerGram,
            String remarks
    ) {}

    @Builder
    public record CreateInvoicePaymentRequest(
            String paymentMode, // CASH, UPI, CARD, SCHEME_VOUCHER, OLD_GOLD, LOYALTY_POINTS
            Long amountPaise,
            String transactionReference
    ) {}

    @Builder
    public record InvoiceDto(
            UUID id,
            UUID branchId,
            String invoiceNumber,
            LocalDate invoiceDate,
            String financialYear,
            UUID customerId,
            String customerName,
            String customerPhone,
            String customerAddress,
            String customerStateCode,
            String customerGstin,
            String storeStateCode,
            Boolean isInterstate,
            Long grossMetalValuePaise,
            Long totalMakingChargesPaise,
            Long totalStoneValuePaise,
            Long discountPaise,
            Long taxableAmountPaise,
            BigDecimal cgstRatePercent,
            Long cgstPaise,
            BigDecimal sgstRatePercent,
            Long sgstPaise,
            BigDecimal igstRatePercent,
            Long igstPaise,
            Long totalGstPaise,
            Long roundOffPaise,
            Long netInvoiceAmountPaise,
            Long oldGoldExchangeValuePaise,
            Long schemeVoucherRedemptionPaise,
            String schemeVoucherCode,
            Long loyaltyDiscountPaise,
            Long finalCashCardUpiPaidPaise,
            String status,
            List<InvoiceItemDto> items,
            List<InvoiceOldGoldItemDto> oldGoldItems,
            List<InvoicePaymentDto> payments,
            OffsetDateTime createdAt
    ) {}

    @Builder
    public record InvoiceItemDto(
            UUID id,
            UUID stockItemId,
            String itemDescription,
            String hsnCode,
            String tagNo,
            String huid,
            String metal,
            String purity,
            BigDecimal grossWeightGrams,
            BigDecimal netWeightGrams,
            Long ratePaisePerGram,
            Long metalValuePaise,
            Long makingChargePaise,
            Long stonePricePaise,
            Long taxableValuePaise,
            BigDecimal gstRatePercent,
            Long gstPaise,
            Long totalItemPaise
    ) {}

    @Builder
    public record InvoiceOldGoldItemDto(
            UUID id,
            String itemDescription,
            BigDecimal grossWeightGrams,
            String purityAssessed,
            BigDecimal meltingLossPercent,
            BigDecimal netPureWeightGrams,
            Long buyRatePaisePerGram,
            Long exchangeValuePaise,
            String remarks
    ) {}

    @Builder
    public record InvoicePaymentDto(
            UUID id,
            String paymentMode,
            Long amountPaise,
            String transactionReference
    ) {}

    @Builder
    public record CreateCreditNoteRequest(
            @NotBlank String reason, // CUSTOMER_RETURN, DEFECT_EXCHANGE, BILLING_CORRECTION
            Long refundAmountPaise,
            String refundMode, // STORE_CREDIT_VOUCHER, CASH, UPI, BANK_TRANSFER
            String notes
    ) {}

    @Builder
    public record CreditNoteDto(
            UUID id,
            String creditNoteNumber,
            UUID originalInvoiceId,
            LocalDate issueDate,
            String reason,
            Long refundAmountPaise,
            String refundMode,
            String notes,
            String status,
            OffsetDateTime createdAt
    ) {}
}
