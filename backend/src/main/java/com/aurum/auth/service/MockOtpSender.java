package com.aurum.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "aurum.providers.otp", havingValue = "mock", matchIfMissing = true)
public class MockOtpSender implements OtpSender {

    @Override
    public void sendOtp(String mobileNumber, String otp) {
        log.info("[MOCK-OTP-SENDER] Sent OTP: {} to Mobile: {}", otp, mobileNumber);
    }
}
