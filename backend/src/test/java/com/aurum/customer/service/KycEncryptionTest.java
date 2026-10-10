package com.aurum.customer.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KycEncryptionTest {

    private KycEncryptionService encryptionService;

    @BeforeEach
    void setUp() {
        encryptionService = new KycEncryptionService("aurum-test-encryption-key-32bytes!");
    }

    @Test
    void shouldEncryptAndDecryptPanSuccessfully() {
        String originalPan = "ABCDE1234F";
        String encrypted = encryptionService.encrypt(originalPan);

        assertThat(encrypted).isNotNull();
        assertThat(encrypted).isNotEqualTo(originalPan);

        String decrypted = encryptionService.decrypt(encrypted);
        assertThat(decrypted).isEqualTo(originalPan);
    }

    @Test
    void shouldEncryptAndDecryptAadhaarSuccessfully() {
        String originalAadhaar = "987654321098";
        String encrypted = encryptionService.encrypt(originalAadhaar);

        assertThat(encrypted).isNotNull();
        assertThat(encrypted).isNotEqualTo(originalAadhaar);

        String decrypted = encryptionService.decrypt(encrypted);
        assertThat(decrypted).isEqualTo(originalAadhaar);
    }

    @Test
    void shouldMaskPanLeavingOnlyLastFourCharacters() {
        String pan = "ABCDE1234F";
        String masked = encryptionService.maskPan(pan);
        assertThat(masked).isEqualTo("XXXXXX234F");
        assertThat(masked).doesNotContain("ABCDE1");
    }

    @Test
    void shouldMaskAadhaarLeavingOnlyLastFourDigits() {
        String aadhaar = "123456789012";
        String masked = encryptionService.maskAadhaar(aadhaar);
        assertThat(masked).isEqualTo("XXXXXXXX9012");
        assertThat(masked).doesNotContain("12345678");
    }

    @Test
    void shouldHandleNullAndEmptyInputsGracefully() {
        assertThat(encryptionService.encrypt(null)).isNull();
        assertThat(encryptionService.decrypt(null)).isNull();
        assertThat(encryptionService.maskPan(null)).isNull();
        assertThat(encryptionService.maskAadhaar(null)).isNull();
    }
}
