package com.aurum.common.monitoring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability
@ActiveProfiles("test")
public class MonitoringAndAlertsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AurumMetricsService metricsService;

    @Test
    @DisplayName("1. Actuator Health: Health check endpoint reports UP")
    void testActuatorHealth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("2. Micrometer Prometheus: /actuator/prometheus exports JVM, DB, and custom metrics")
    void testPrometheusEndpoint() throws Exception {
        // Record sample business events
        metricsService.recordPayment("demo-tenant", "SUCCESS", "RAZORPAY", 250000);
        metricsService.recordChitInstalment("demo-tenant", 500000);
        metricsService.recordRateTick("MOCK", 42);
        metricsService.recordOrderPlaced("demo-tenant");

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jvm_memory_used_bytes")))
                .andExpect(content().string(containsString("hikaricp_connections")))
                .andExpect(content().string(containsString("aurum_payments_total")))
                .andExpect(content().string(containsString("aurum_chit_collections_total")));
    }

    @Test
    @DisplayName("3. Alertmanager Webhook: Receiver processes Prometheus alert notifications")
    void testAlertWebhookReceiver() throws Exception {
        String payload = """
                {
                  "receiver": "default-webhook",
                  "status": "firing",
                  "alerts": [
                    {
                      "status": "firing",
                      "labels": {
                        "alertname": "HighHttp5xxErrorRate",
                        "severity": "critical",
                        "category": "application"
                      },
                      "annotations": {
                        "summary": "High HTTP 5xx error rate detected",
                        "description": "5xx errors exceed 2% over 2 minutes."
                      },
                      "startsAt": "2026-10-11T05:00:00Z"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/public/alerts/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(containsString("Processed 1 alert notifications")));
    }
}
