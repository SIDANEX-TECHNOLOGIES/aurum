package com.aurum.rates;

import com.aurum.common.context.TenantContext;
import com.aurum.digigold.api.DigiGoldDtos;
import com.aurum.digigold.domain.CustomerMetalWallet;
import com.aurum.digigold.domain.WalletLedger;
import com.aurum.digigold.repo.CustomerMetalWalletRepository;
import com.aurum.digigold.repo.WalletLedgerRepository;
import com.aurum.digigold.service.DigiGoldService;
import com.aurum.rates.api.RateDtos;
import com.aurum.rates.domain.MetalRate;
import com.aurum.rates.repo.MetalRateRepository;
import com.aurum.rates.repo.RateAlertRepository;
import com.aurum.rates.service.MetalRateService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class RatesAndDigiGoldIntegrationTest {

    @Autowired
    private MetalRateService metalRateService;

    @Autowired
    private DigiGoldService digiGoldService;

    @Autowired
    private MetalRateRepository metalRateRepository;

    @Autowired
    private RateAlertRepository rateAlertRepository;

    @Autowired
    private CustomerMetalWalletRepository walletRepository;

    @Autowired
    private WalletLedgerRepository ledgerRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private com.aurum.customer.repo.CustomerRepository customerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private UUID tenantId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.findByCode("demo-jewellers")
                .orElseGet(() -> tenantRepository.save(Tenant.builder()
                        .name("Demo Jewellers")
                        .code("demo-jewellers")
                        .status("ACTIVE")
                        .build()));
        tenantId = tenant.getId();
        TenantContext.setTenantId(tenantId);

        com.aurum.customer.domain.Customer customer = customerRepository.save(com.aurum.customer.domain.Customer.builder()
                .tenantId(tenantId)
                .customerCode("CUST-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Radha Krishna")
                .phone("9" + (System.currentTimeMillis() % 1000000000L))
                .referralCode("AURUM-" + UUID.randomUUID().toString().substring(0, 6))
                .build());
        customerId = customer.getId();
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should fetch current rates and update rates manually")
    void testRatesManagement() {
        List<RateDtos.RateResponse> currentRates = metalRateService.getCurrentRates(tenantId);
        assertThat(currentRates).isNotEmpty();

        // Update rates
        RateDtos.BatchUpdateRatesRequest updateReq = RateDtos.BatchUpdateRatesRequest.builder()
                .rates(List.of(
                        RateDtos.UpdateRateRequest.builder()
                                .metal("GOLD")
                                .purity("22K")
                                .sellRatePaise(690000L) // ₹6,900/g
                                .buyRatePaise(670000L)  // ₹6,700/g
                                .build()
                ))
                .build();

        List<RateDtos.RateResponse> updated = metalRateService.updateRates(tenantId, updateReq, "admin-test");
        assertThat(updated).hasSize(1);
        assertThat(updated.get(0).getSellRatePaise()).isEqualTo(690000L);

        // Fetch history
        RateDtos.RateHistoryResponse history = metalRateService.getRateHistory(tenantId, "GOLD", "22K", "1W");
        assertThat(history.getHistory()).isNotEmpty();
    }

    @Test
    @DisplayName("Should create rate alert and trigger when rate moves")
    void testRateAlerts() {
        RateDtos.CreateRateAlertRequest alertReq = RateDtos.CreateRateAlertRequest.builder()
                .metal("GOLD")
                .purity("22K")
                .targetRatePaise(700000L)
                .direction("ABOVE")
                .isRepeating(false)
                .build();

        RateDtos.RateAlertResponse alert = metalRateService.createAlert(tenantId, customerId, alertReq);
        assertThat(alert.getIsActive()).isTrue();

        // Trigger by updating rate above target
        RateDtos.BatchUpdateRatesRequest updateReq = RateDtos.BatchUpdateRatesRequest.builder()
                .rates(List.of(
                        RateDtos.UpdateRateRequest.builder()
                                .metal("GOLD")
                                .purity("22K")
                                .sellRatePaise(705000L)
                                .buyRatePaise(685000L)
                                .build()
                ))
                .build();

        metalRateService.updateRates(tenantId, updateReq, "admin-test");

        var triggeredAlert = rateAlertRepository.findById(alert.getId()).orElseThrow();
        assertThat(triggeredAlert.getTriggeredAt()).isNotNull();
        assertThat(triggeredAlert.getIsActive()).isFalse(); // Deactivated since one-shot
    }

    @Test
    @DisplayName("Should generate live quote, enforce disclaimer, execute buy and update holdings")
    void testDigiGoldBuyWorkflow() {
        // 1. Get Quote
        DigiGoldDtos.DigiQuoteRequest quoteReq = DigiGoldDtos.DigiQuoteRequest.builder()
                .metal("GOLD")
                .amountPaise(100000L) // ₹1,000
                .quoteType("BUY")
                .build();

        DigiGoldDtos.DigiQuoteResponse quote = digiGoldService.getQuote(tenantId, quoteReq);
        assertThat(quote.getQuoteId()).startsWith("QUOTE-GOLD-");
        assertThat(quote.getGrams()).isPositive();
        assertThat(quote.getSecondsRemaining()).isGreaterThan(0);

        // 2. Buy before disclaimer must throw
        DigiGoldDtos.BuyDigiMetalRequest buyReq = DigiGoldDtos.BuyDigiMetalRequest.builder()
                .quoteId(quote.getQuoteId())
                .build();

        assertThatThrownBy(() -> digiGoldService.buyMetal(tenantId, customerId, buyReq))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("disclaimer");

        // 3. Accept disclaimer
        digiGoldService.acceptDisclaimer(tenantId, customerId);

        // 4. Buy succeeds
        DigiGoldDtos.WalletHoldingsResponse holdings = digiGoldService.buyMetal(tenantId, customerId, buyReq);
        assertThat(holdings.getGoldGrams()).isEqualByComparingTo(quote.getGrams());
        assertThat(holdings.getGoldValuationPaise()).isPositive();

        // 5. Verify ledger entry was created
        List<WalletLedger> ledger = ledgerRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        assertThat(ledger).hasSize(1);
        assertThat(ledger.get(0).getEntryType()).isEqualTo("BUY");
        assertThat(ledger.get(0).getAmountGrams()).isEqualByComparingTo(quote.getGrams());

        // 6. Double submit of same quote must fail
        assertThatThrownBy(() -> digiGoldService.buyMetal(tenantId, customerId, buyReq))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("consumed");
    }

    @Test
    @DisplayName("Should sell digital metal, deduct balance, create payout and review")
    void testDigiGoldSellWorkflow() {
        // Setup initial balance
        digiGoldService.acceptDisclaimer(tenantId, customerId);
        CustomerMetalWallet wallet = digiGoldService.getOrCreateWallet(tenantId, customerId);
        wallet.setGoldBalanceGrams(new BigDecimal("5.000"));
        walletRepository.save(wallet);

        // Quote for sell 1.000g
        DigiGoldDtos.DigiQuoteRequest quoteReq = DigiGoldDtos.DigiQuoteRequest.builder()
                .metal("GOLD")
                .grams(new BigDecimal("1.000"))
                .quoteType("SELL")
                .build();
        DigiGoldDtos.DigiQuoteResponse quote = digiGoldService.getQuote(tenantId, quoteReq);

        // Sell
        DigiGoldDtos.SellDigiMetalRequest sellReq = DigiGoldDtos.SellDigiMetalRequest.builder()
                .quoteId(quote.getQuoteId())
                .grams(new BigDecimal("1.000"))
                .payoutChannel("UPI")
                .payoutDetails("customer@okaxis")
                .build();

        DigiGoldDtos.SellPayoutResponse payout = digiGoldService.sellMetal(tenantId, customerId, sellReq);
        assertThat(payout.getStatus()).isEqualTo("PENDING");
        assertThat(payout.getAmountPaise()).isPositive();

        // Check wallet reduced by 1.000g
        CustomerMetalWallet updatedWallet = digiGoldService.getOrCreateWallet(tenantId, customerId);
        assertThat(updatedWallet.getGoldBalanceGrams()).isEqualByComparingTo(new BigDecimal("4.000"));

        // Staff approve payout
        DigiGoldDtos.ReviewPayoutRequest reviewReq = DigiGoldDtos.ReviewPayoutRequest.builder()
                .action("APPROVE")
                .build();
        DigiGoldDtos.SellPayoutResponse reviewed = digiGoldService.reviewPayout(tenantId, payout.getId(), reviewReq, UUID.randomUUID());
        assertThat(reviewed.getStatus()).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("Append-only database trigger must reject UPDATE or DELETE on wallet_ledger")
    void testWalletLedgerAppendOnlyProtection() {
        digiGoldService.acceptDisclaimer(tenantId, customerId);
        CustomerMetalWallet wallet = digiGoldService.getOrCreateWallet(tenantId, customerId);

        WalletLedger ledger = WalletLedger.builder()
                .tenantId(tenantId)
                .walletId(wallet.getId())
                .customerId(customerId)
                .metal("GOLD")
                .entryType("TEST")
                .amountGrams(new BigDecimal("1.000"))
                .ratePaisePerGram(700000L)
                .totalPaise(700000L)
                .balanceAfterGrams(new BigDecimal("1.000"))
                .build();
        WalletLedger saved = ledgerRepository.save(ledger);

        // Direct SQL update should fail with trigger exception
        transactionTemplate.execute(status -> {
            jdbcTemplate.execute("SET LOCAL app.current_tenant_id = '" + tenantId + "'");
            assertThatThrownBy(() -> {
                jdbcTemplate.update("UPDATE wallet_ledger SET total_paise = 9999 WHERE id = ?", saved.getId());
            }).hasMessageContaining("Updates and deletions are strictly prohibited");
            return null;
        });
    }
}
