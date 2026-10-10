package com.aurum.insights.adapter;

import com.aurum.insights.api.AiInsightDto;

import java.util.List;
import java.util.UUID;

/**
 * Adapter interface for AI Insights generation (Rule 3 - Zero Dev Cost).
 */
public interface InsightsProvider {
    List<AiInsightDto> generateInsights(UUID tenantId);
    String getProviderName();
}
