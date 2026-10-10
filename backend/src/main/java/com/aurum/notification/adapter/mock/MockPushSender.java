package com.aurum.notification.adapter.mock;

import com.aurum.notification.adapter.PushSender;
import com.aurum.notification.adapter.SendResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "aurum.notification.push.provider", havingValue = "MOCK", matchIfMissing = true)
public class MockPushSender implements PushSender {

    @Override
    public SendResult sendPush(String deviceTokenOrTopic, String title, String body, Map<String, String> data) {
        String msgId = "PUSH-MOCK-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("[MOCK PUSH SENDER (₹0 cost)] To: {} | MsgId: {} | Title: {} | Body: {} | DataKeys: {}",
                deviceTokenOrTopic, msgId, title, body, data != null ? data.keySet() : "none");
        return SendResult.success(msgId);
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}
