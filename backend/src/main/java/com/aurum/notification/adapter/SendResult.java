package com.aurum.notification.adapter;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendResult {
    private boolean success;
    private String externalMessageId;
    private String errorReason;

    public static SendResult success(String messageId) {
        return SendResult.builder()
                .success(true)
                .externalMessageId(messageId)
                .build();
    }

    public static SendResult failure(String reason) {
        return SendResult.builder()
                .success(false)
                .errorReason(reason)
                .build();
    }
}
