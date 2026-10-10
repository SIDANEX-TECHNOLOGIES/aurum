package com.aurum.notification.adapter.mock;

import com.aurum.notification.adapter.SendResult;
import com.aurum.notification.adapter.WhatsAppSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "aurum.notification.whatsapp.provider", havingValue = "MOCK", matchIfMissing = true)
public class MockWhatsAppSender implements WhatsAppSender {

    @Override
    public SendResult sendWhatsApp(String phoneNumber, String message, String templateCode) {
        String msgId = "WA-MOCK-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("[MOCK WHATSAPP SENDER (₹0 cost)] To: {} | MsgId: {} | Template: {} | Body: {}",
                phoneNumber, msgId, templateCode, message);
        return SendResult.success(msgId);
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}
