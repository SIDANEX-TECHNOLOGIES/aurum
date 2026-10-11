package com.aurum.common.monitoring;

import com.aurum.common.api.ApiResponse;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/public/alerts")
public class AlertWebhookController {

    @PostMapping("/webhook")
    public ResponseEntity<ApiResponse<String>> receiveAlert(@RequestBody AlertmanagerPayload payload) {
        if (payload == null || payload.getAlerts() == null) {
            return ResponseEntity.ok(ApiResponse.ok("No alerts payload"));
        }

        for (AlertItem alert : payload.getAlerts()) {
            String alertName = alert.getLabels() != null ? alert.getLabels().get("alertname") : "UnknownAlert";
            String severity = alert.getLabels() != null ? alert.getLabels().get("severity") : "info";
            String summary = alert.getAnnotations() != null ? alert.getAnnotations().get("summary") : "";
            String description = alert.getAnnotations() != null ? alert.getAnnotations().get("description") : "";
            String status = alert.getStatus();

            if ("firing".equalsIgnoreCase(status)) {
                log.error("[ALERTMANAGER FIRING] [{}] {}: {} - {}", severity.toUpperCase(), alertName, summary, description);
            } else {
                log.info("[ALERTMANAGER RESOLVED] [{}] {}: {}", severity.toUpperCase(), alertName, summary);
            }
        }

        return ResponseEntity.ok(ApiResponse.ok("Processed " + payload.getAlerts().size() + " alert notifications"));
    }

    @Data
    public static class AlertmanagerPayload {
        private String receiver;
        private String status; // firing or resolved
        private List<AlertItem> alerts;
        private Map<String, String> commonLabels;
        private Map<String, String> commonAnnotations;
    }

    @Data
    public static class AlertItem {
        private String status;
        private Map<String, String> labels;
        private Map<String, String> annotations;
        private String startsAt;
        private String endsAt;
    }
}
