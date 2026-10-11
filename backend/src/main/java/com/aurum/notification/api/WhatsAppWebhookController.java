package com.aurum.notification.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/public/whatsapp/webhook")
@Tag(name = "WhatsApp Webhook", description = "Meta WhatsApp Business Platform Webhook verification & ingestion")
public class WhatsAppWebhookController {

    private final ObjectMapper objectMapper;

    @Value("${aurum.notification.whatsapp.verify-token:${WHATSAPP_WEBHOOK_VERIFY_TOKEN:aurum_wa_verify_prod_token}}")
    private String configuredVerifyToken = "aurum_wa_verify_prod_token";

    public WhatsAppWebhookController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public WhatsAppWebhookController(ObjectMapper objectMapper, String configuredVerifyToken) {
        this.objectMapper = objectMapper;
        this.configuredVerifyToken = configuredVerifyToken != null ? configuredVerifyToken : "aurum_wa_verify_prod_token";
    }

    /**
     * Webhook Verification Endpoint (Meta Handshake).
     * Meta sends a GET request with hub.mode, hub.verify_token, and hub.challenge.
     * Must return the hub.challenge in raw plain text with HTTP 200.
     */
    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    @Operation(summary = "Meta Webhook Verification Handshake")
    public ResponseEntity<String> verifyWebhook(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String token,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {

        log.info("Received WhatsApp webhook verification request: mode={}, token={}", mode, token);

        if ("subscribe".equals(mode) && configuredVerifyToken.equals(token)) {
            log.info("WhatsApp webhook verified successfully. Returning challenge.");
            return ResponseEntity.ok(challenge);
        } else {
            log.warn("WhatsApp webhook verification failed. Token mismatch or invalid mode.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Verification token mismatch");
        }
    }

    /**
     * Webhook Event Ingestion Endpoint.
     * Meta sends POST requests with JSON payload when users send messages or message statuses change.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Meta Webhook Event Ingestion")
    public ResponseEntity<String> handleIncomingEvent(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature) {

        log.info("Received WhatsApp webhook payload (signature present: {})", signature != null);

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            // Parse entry -> changes -> value -> messages / statuses
            if (root.has("entry")) {
                for (JsonNode entry : root.path("entry")) {
                    for (JsonNode change : entry.path("changes")) {
                        JsonNode value = change.path("value");
                        if (value.has("messages")) {
                            for (JsonNode msg : value.path("messages")) {
                                String from = msg.path("from").asText();
                                String text = msg.path("text").path("body").asText();
                                log.info("[WHATSAPP INCOMING MESSAGE] From: {} | Body: '{}'", from, text);
                            }
                        }
                        if (value.has("statuses")) {
                            for (JsonNode status : value.path("statuses")) {
                                log.info("[WHATSAPP STATUS UPDATE] ID: {} | Status: {}",
                                        status.path("id").asText(),
                                        status.path("status").asText());
                            }
                        }
                    }
                }
            }
            // Meta strictly expects HTTP 200 within 3 seconds
            return ResponseEntity.ok("EVENT_RECEIVED");
        } catch (Exception e) {
            log.error("Error parsing WhatsApp webhook payload", e);
            // Even on parse errors, returning 200 prevents Meta from endlessly retrying invalid payloads
            return ResponseEntity.ok("EVENT_RECEIVED");
        }
    }
}
