package com.aurum.notification.adapter.mock;

import com.aurum.notification.adapter.EmailSender;
import com.aurum.notification.adapter.SendResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "aurum.notification.email.provider", havingValue = "MOCK", matchIfMissing = true)
public class MockEmailSender implements EmailSender {

    @Override
    public SendResult sendEmail(String toEmail, String subject, String bodyHtml) {
        String msgId = "EMAIL-MOCK-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("[MOCK EMAIL SENDER (₹0 cost)] To: {} | MsgId: {} | Subject: {} | Length: {} chars",
                toEmail, msgId, subject, bodyHtml != null ? bodyHtml.length() : 0);
        return SendResult.success(msgId);
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}
