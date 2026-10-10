package com.aurum.auth.service;

public interface OtpSender {
    void sendOtp(String mobileNumber, String otp);
}
