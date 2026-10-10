package com.aurum.payment.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class UpiPaymentService {

    /**
     * Builds NPCI standard UPI Intent String:
     * upi://pay?pa=...&pn=...&am=...&cu=INR&tn=...&tr=...
     */
    public String buildUpiIntentUri(String payeeVpa, String payeeName, long amountPaise, String orderId, String note) {
        String effectiveVpa = (payeeVpa != null && !payeeVpa.isBlank()) ? payeeVpa : "demo.jewellers@upi";
        String effectiveName = (payeeName != null && !payeeName.isBlank()) ? payeeName : "AURUM Jewellers";
        double amountRupees = amountPaise / 100.0;
        String formattedAmount = String.format("%.2f", amountRupees);

        String encodedName = URLEncoder.encode(effectiveName, StandardCharsets.UTF_8);
        String encodedNote = URLEncoder.encode(note != null ? note : "Gold Savings Instalment", StandardCharsets.UTF_8);

        return String.format(
                "upi://pay?pa=%s&pn=%s&am=%s&cu=INR&tn=%s&tr=%s",
                effectiveVpa, encodedName, formattedAmount, encodedNote, orderId
        );
    }

    /**
     * Generates Base64 Data URI PNG of the QR code using ZXing.
     */
    public String generateUpiQrBase64(String upiIntentUri, int width, int height) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(upiIntentUri, BarcodeFormat.QR_CODE, width, height);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", out);
            byte[] bytes = out.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.error("Failed to generate UPI QR code", e);
            return "";
        }
    }

    /**
     * Generates app-specific deep links for 3-tap UPI payment on mobile.
     */
    public Map<String, String> generateDeepLinks(String upiIntentUri) {
        Map<String, String> deepLinks = new HashMap<>();
        deepLinks.put("generic", upiIntentUri);
        // Replace scheme for dedicated UPI app deep links
        String query = upiIntentUri.replace("upi://pay?", "");
        deepLinks.put("gpay", "tez://upi/pay?" + query);
        deepLinks.put("phonepe", "phonepe://pay?" + query);
        deepLinks.put("paytm", "paytmmp://pay?" + query);
        return deepLinks;
    }
}
