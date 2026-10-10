package com.aurum.insights.api;

import lombok.Builder;

import java.util.Map;

@Builder
public record AiInsightDto(
        String id,
        String category,
        String title,
        String description,
        Map<String, Object> evidenceMetrics,
        String priority, // HIGH, MEDIUM, LOW
        String actionType, // BROADCAST_CAMPAIGN, STOCK_REORDER, COLLECTION_FOLLOWUP, PROMOTIONAL_OFFER
        Map<String, Object> actionPayload
) {}
