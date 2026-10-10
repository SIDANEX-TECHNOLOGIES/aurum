package com.aurum.digigold.service.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DigiGoldQuote {
    private String quoteId;
    private String metal;
    private String quoteType; // BUY, SELL
    private BigDecimal grams;
    private Long ratePaisePerGram;
    private Long totalPaise;
    private OffsetDateTime expiresAt;
}
