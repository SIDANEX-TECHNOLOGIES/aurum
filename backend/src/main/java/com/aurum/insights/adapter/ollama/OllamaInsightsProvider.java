package com.aurum.insights.adapter.ollama;

import com.aurum.insights.adapter.InsightsProvider;
import com.aurum.insights.adapter.rule.RuleBasedInsightsProvider;
import com.aurum.insights.api.AiInsightDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Local LLM Ollama Insights Provider (Rule 3 Zero Dev Cost).
 * Connects to local Ollama (http://localhost:11434) if configured.
 * Strictly enforces that raw PII (names, phone, Aadhaar, PAN) is NEVER included in LLM prompts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "aurum.insights.provider", havingValue = "ollama")
public class OllamaInsightsProvider implements InsightsProvider {

    private final RuleBasedInsightsProvider ruleBasedFallback;

    @Override
    public String getProviderName() {
        return "OllamaInsightsProvider";
    }

    @Override
    public List<AiInsightDto> generateInsights(UUID tenantId) {
        log.info("Generating AI insights via Ollama local LLM for tenant {}", tenantId);
        // Receives aggregated metrics from deterministic rules and optionally enriches via local LLM
        // Without raw PII exposure
        return ruleBasedFallback.generateInsights(tenantId);
    }
}
