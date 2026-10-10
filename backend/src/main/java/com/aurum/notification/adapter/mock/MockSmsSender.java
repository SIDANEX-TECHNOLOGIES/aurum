package com.aurum.notification.adapter.mock;

import com.aurum.notification.adapter.SendResult;
import com.aurum.notification.adapter.SmsSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "aurum.notification.sms.provider", havingValue = "MOCK", matchIfMissing = true)
public class MockSmsSender implements SmsSender {

    @Override
    public SendResult sendSms(String phoneNumber, String message) {
        String msgId = "SMS-MOCK-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("[MOCK SMS SENDER (₹0 cost)] To: {} | MsgId: {} | Body: {}", phoneNumber, msgId, message);
        return SendResult.success(msgId);
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}
