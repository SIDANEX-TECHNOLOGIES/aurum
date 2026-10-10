package com.aurum.catalog.service;

import com.aurum.catalog.api.CatalogDtos.PriceBreakdownDto;
import com.aurum.catalog.domain.Product;
import com.aurum.rates.api.RateDtos.RateResponse;
import com.aurum.rates.service.MetalRateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PricingService {

    private final MetalRateService metalRateService;

    /**
     * Calculates transparent live retail price for a jewellery product:
     * Price = (Net Weight × Live Bullion Rate) + Making Charge + Stone Price + 3% GST
     */
    public PriceBreakdownDto calculatePrice(UUID tenantId, Product product) {
        long ratePerGram = resolveRatePerGram(tenantId, product.getMetal(), product.getPurity());

        // 1. Metal Value
        BigDecimal netWeight = product.getNetWeightGrams() != null ? product.getNetWeightGrams() : BigDecimal.ZERO;
        long metalAmountPaise = netWeight.multiply(BigDecimal.valueOf(ratePerGram))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();

        // 2. Making Charges
        String mcType = product.getMakingChargeType() != null ? product.getMakingChargeType().toUpperCase() : "PERCENTAGE";
        BigDecimal mcValue = product.getMakingChargeValue() != null ? product.getMakingChargeValue() : BigDecimal.valueOf(12.0);
        long makingChargePaise;

        if ("PER_GRAM".equals(mcType)) {
            // mcValue is in ₹ per gram
            makingChargePaise = netWeight.multiply(mcValue)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValue();
        } else if ("FLAT".equals(mcType)) {
            // mcValue is flat ₹
            makingChargePaise = mcValue.multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValue();
        } else {
            // PERCENTAGE of metal value
            makingChargePaise = BigDecimal.valueOf(metalAmountPaise)
                    .multiply(mcValue)
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                    .longValue();
        }

        // 3. Stone Charges
        long stoneAmountPaise = product.getStonePricePaise() != null ? product.getStonePricePaise() : 0L;

        // 4. Subtotal
        long subtotalPaise = metalAmountPaise + makingChargePaise + stoneAmountPaise;

        // 5. GST (3% on precious jewellery in India)
        long gstPaise = BigDecimal.valueOf(subtotalPaise)
                .multiply(BigDecimal.valueOf(3))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .longValue();

        // 6. Total Retail Price
        long totalPayablePaise = subtotalPaise + gstPaise;

        String formattedSummary = String.format(
                "Net Wt %sg @ ₹%s/g = ₹%s + Making (%s) ₹%s + Stones ₹%s + GST (3%%) ₹%s = Total ₹%s",
                netWeight.stripTrailingZeros().toPlainString(),
                formatRupees(ratePerGram),
                formatRupees(metalAmountPaise),
                formatMcDescription(mcType, mcValue),
                formatRupees(makingChargePaise),
                formatRupees(stoneAmountPaise),
                formatRupees(gstPaise),
                formatRupees(totalPayablePaise)
        );

        return PriceBreakdownDto.builder()
                .metalRatePaisePerGram(ratePerGram)
                .netWeightGrams(netWeight)
                .metalAmountPaise(metalAmountPaise)
                .makingChargeType(mcType)
                .makingChargeValue(mcValue)
                .makingChargePaise(makingChargePaise)
                .stoneAmountPaise(stoneAmountPaise)
                .subtotalPaise(subtotalPaise)
                .gstPercentage(3.0)
                .gstPaise(gstPaise)
                .totalPayablePaise(totalPayablePaise)
                .formattedSummary(formattedSummary)
                .build();
    }

    private long resolveRatePerGram(UUID tenantId, String metal, String purity) {
        try {
            List<RateResponse> current = metalRateService.getCurrentRates(tenantId);
            for (RateResponse r : current) {
                if (r.getMetal().equalsIgnoreCase(metal) && r.getPurity().equalsIgnoreCase(purity)) {
                    return r.getSellRatePaise();
                }
            }
        } catch (Exception e) {
            log.warn("Could not fetch current rates for tenant {}, using base rate: {}", tenantId, e.getMessage());
        }

        // Industry standard fallback rates
        if ("SILVER".equalsIgnoreCase(metal)) {
            return "925".equalsIgnoreCase(purity) ? 8800L : 9500L; // ₹88/g or ₹95/g
        }
        if ("18K".equalsIgnoreCase(purity)) {
            return 562500L; // ₹5,625/g
        }
        if ("24K".equalsIgnoreCase(purity)) {
            return 750000L; // ₹7,500/g
        }
        return 687500L; // 22K standard: ₹6,875/g
    }

    private String formatRupees(long paise) {
        return String.format("%,d", paise / 100);
    }

    private String formatMcDescription(String type, BigDecimal value) {
        if ("PER_GRAM".equals(type)) return "₹" + value + "/g";
        if ("FLAT".equals(type)) return "Flat ₹" + value;
        return value.stripTrailingZeros().toPlainString() + "%";
    }
}
