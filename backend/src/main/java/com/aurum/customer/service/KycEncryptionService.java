package com.aurum.customer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Slf4j
@Service
public class KycEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public KycEncryptionService(
            @Value("${aurum.security.kyc-encryption-key:aurum-secret-encryption-key-32b!}") String keyString) {
        byte[] keyBytes = keyString.getBytes(StandardCharsets.UTF_8);
        byte[] validKey = new byte[32]; // 256 bits
        System.arraycopy(keyBytes, 0, validKey, 0, Math.min(keyBytes.length, 32));
        this.secretKey = new SecretKeySpec(validKey, "AES");
    }

    /**
     * Encrypt sensitive KYC string (PAN or Aadhaar) with AES-GCM.
     */
    public String encrypt(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            return null;
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec);

            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
            byteBuffer.put(iv);
            byteBuffer.put(cipherText);

            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            log.error("Failed to encrypt KYC attribute", e);
            throw new RuntimeException("Encryption error during KYC processing", e);
        }
    }

    /**
     * Decrypt sensitive KYC string with AES-GCM.
     */
    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isBlank()) {
            return null;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(encryptedText);
            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);

            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);

            byte[] cipherText = new byte[byteBuffer.remaining()];
            byteBuffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] plainTextBytes = cipher.doFinal(cipherText);
            return new String(plainTextBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Failed to decrypt KYC attribute", e);
            throw new RuntimeException("Decryption error during KYC processing", e);
        }
    }

    /**
     * Mask PAN: 10 chars, show only last 4. e.g. ABCDE1234F -> XXXXXX234F
     */
    public String maskPan(String pan) {
        if (pan == null || pan.isBlank()) return null;
        String clean = pan.trim().toUpperCase();
        if (clean.length() <= 4) return clean;
        return "X".repeat(clean.length() - 4) + clean.substring(clean.length() - 4);
    }

    /**
     * Mask Aadhaar: 12 digits, show only last 4. e.g. 123456789012 -> XXXXXXXX9012
     */
    public String maskAadhaar(String aadhaar) {
        if (aadhaar == null || aadhaar.isBlank()) return null;
        String clean = aadhaar.replaceAll("\\s+", "");
        if (clean.length() <= 4) return clean;
        return "X".repeat(clean.length() - 4) + clean.substring(clean.length() - 4);
    }
}
