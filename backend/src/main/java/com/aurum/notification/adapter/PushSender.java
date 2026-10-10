package com.aurum.notification.adapter;

import java.util.Map;

public interface PushSender {
    SendResult sendPush(String deviceTokenOrTopic, String title, String body, Map<String, String> data);
    String getProviderName();
}
