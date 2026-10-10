package com.aurum.notification.adapter;

public interface SmsSender {
    SendResult sendSms(String phoneNumber, String message);
    String getProviderName();
}
