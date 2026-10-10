package com.aurum.notification.adapter;

public interface WhatsAppSender {
    SendResult sendWhatsApp(String phoneNumber, String message, String templateCode);
    String getProviderName();
}
