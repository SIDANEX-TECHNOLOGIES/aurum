package com.aurum.notification.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class WhatsAppWebhookIntegrationTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        WhatsAppWebhookController controller = new WhatsAppWebhookController(
                new ObjectMapper(),
                "aurum_wa_verify_prod_token"
        );
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("1. Meta GET verification succeeds when verify_token matches and returns challenge")
    void testWebhookVerificationSuccess() throws Exception {
        mockMvc.perform(get("/api/v1/public/whatsapp/webhook")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "aurum_wa_verify_prod_token")
                        .param("hub.challenge", "1158201444"))
                .andExpect(status().isOk())
                .andExpect(content().string("1158201444"));
    }

    @Test
    @DisplayName("2. Meta GET verification returns 403 Forbidden when verify_token is invalid")
    void testWebhookVerificationFailure() throws Exception {
        mockMvc.perform(get("/api/v1/public/whatsapp/webhook")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wrong_token_123")
                        .param("hub.challenge", "1158201444"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Meta POST incoming message event is accepted with HTTP 200")
    void testWebhookEventIngestion() throws Exception {
        String metaPayload = """
        {
          "object": "whatsapp_business_account",
          "entry": [
            {
              "id": "102290129340398",
              "changes": [
                {
                  "value": {
                    "messaging_product": "whatsapp",
                    "metadata": {
                      "display_phone_number": "15550783881",
                      "phone_number_id": "106540352242922"
                    },
                    "contacts": [
                      {
                        "profile": {
                          "name": "Sheena Nelson"
                        },
                        "wa_id": "16505551234"
                      }
                    ],
                    "messages": [
                      {
                        "from": "16505551234",
                        "id": "wamid.HBgLMTY1MDM4Nzk0MzkVAgASGBQzQTRBNjU5OUFFRTAzODEwMTQ0RgA=",
                        "timestamp": "1749416383",
                        "type": "text",
                        "text": {
                          "body": "Does it come in another color?"
                        }
                      }
                    ]
                  },
                  "field": "messages"
                }
              ]
            }
          ]
        }
        """;

        mockMvc.perform(post("/api/v1/public/whatsapp/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(metaPayload))
                .andExpect(status().isOk())
                .andExpect(content().string("EVENT_RECEIVED"));
    }
}
