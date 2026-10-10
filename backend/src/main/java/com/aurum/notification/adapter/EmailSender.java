package com.aurum.notification.adapter;

public interface EmailSender {
    SendResult sendEmail(String toEmail, String subject, String bodyHtml);
    String getProviderName();
}
