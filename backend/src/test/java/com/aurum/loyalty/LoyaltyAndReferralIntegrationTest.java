package com.aurum.loyalty;

import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.CreateCustomerRequest;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.customer.service.CustomerService;
import com.aurum.loyalty.api.LoyaltyDtos.*;
import com.aurum.loyalty.domain.LoyaltyTier;
import com.aurum.loyalty.domain.PointsLedger;
import com.aurum.loyalty.repo.*;
import com.aurum.loyalty.service.LoyaltyService;
import com.aurum.loyalty.service.ReferralService;
import com.aurum.loyalty.service.ScratchCardService;
import com.aurum.scheme.api.SchemeDtos.CreateSchemePlanRequest;
import com.aurum.scheme.api.SchemeDtos.EnrolSchemeRequest;
import com.aurum.scheme.api.SchemeDtos.RecordPaymentRequest;
import com.aurum.scheme.service.SchemeService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class LoyaltyAndReferralIntegrationTest {

    @Autowired
    private LoyaltyService loyaltyService;

    @Autowired
    private ReferralService referralService;

    @Autowired
    private ScratchCardService scratchCardService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PointsLedgerRepository pointsLedgerRepository;

    @Autowired
    private LoyaltyTierRepository tierRepository;

    @Autowired
    private RewardCatalogRepository rewardCatalogRepository;

    @Autowired
    private CustomerRewardVoucherRepository voucherRepository;

    @Autowired
    private ScratchCardRepository scratchCardRepository;

    @Autowired
    private ReferralTreeRepository referralTreeRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private UUID tenantId;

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
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("1. Multi-Tier Progression: Points accrual upgrades tier and applies multiplier")
    void testTierProgressionAndPointsAccrual() {
        // Create test customer
        String phone = "98" + (10000000 + (int)(Math.random() * 89999999));
        var custResp = customerService.createCustomer(
                CreateCustomerRequest.builder()
                        .name("Deepa Ramanathan")
                        .phone(phone)
                        .build(),
                null, "TEST"
        );
        UUID customerId = custResp.getId();

        // Initial state: starts at Bronze (0 points)
        CustomerLoyaltyAccountDto account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(0L);
        assertThat(account.getCurrentTier()).isNotNull();
        assertThat(account.getCurrentTier().getTierCode()).isEqualTo("BRONZE");

        // Award 500 points (remains Bronze)
        loyaltyService.awardPoints(tenantId, customerId, 500L, "EARN", "TEST", "1", "Test purchase", null, null);
        account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(500L);
        assertThat(account.getCurrentTier().getTierCode()).isEqualTo("BRONZE");

        // Award 600 more points -> Lifetime earned 1100 -> Crosses 1000 threshold -> Upgrades to SILVER!
        loyaltyService.awardPoints(tenantId, customerId, 600L, "EARN", "TEST", "2", "Festival purchase", null, null);
        account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(1100L);
        assertThat(account.getCurrentTier().getTierCode()).isEqualTo("SILVER");
        assertThat(account.getCurrentTier().getPointsMultiplier()).isEqualByComparingTo(BigDecimal.valueOf(1.25));

        // Now earn 100 base points as Silver member -> With 1.25x multiplier, earns 125 effective points!
        loyaltyService.awardPoints(tenantId, customerId, 100L, "EARN", "TEST", "3", "Silver multiplier test", null, null);
        account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(1225L); // 1100 + 125

        // Verify ledger entries
        var ledgerPage = loyaltyService.getCustomerLedger(tenantId, customerId, PageRequest.of(0, 10));
        assertThat(ledgerPage.getContent()).hasSize(3);
    }

    @Test
    @DisplayName("2. Rule 7 Immutability: PostgreSQL DB trigger prevents points_ledger UPDATE or DELETE")
    void testPointsLedgerImmutability() {
        String phone = "97" + (10000000 + (int)(Math.random() * 89999999));
        var custResp = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Immutability Test Customer").phone(phone).build(),
                null, "TEST"
        );
        UUID customerId = custResp.getId();

        PointsLedger entry = loyaltyService.awardPoints(tenantId, customerId, 250L, "EARN", "TEST", "REF-1", "Test", null, null);
        UUID ledgerId = entry.getId();

        // Attempt direct UPDATE via native SQL -> Must fail with DB trigger exception
        assertThatThrownBy(() -> {
            transactionTemplate.execute(status -> {
                entityManager.createNativeQuery("UPDATE points_ledger SET points = 99999 WHERE id = :id")
                        .setParameter("id", ledgerId)
                        .executeUpdate();
                return null;
            });
        }).hasMessageContaining("points_ledger entries are append-only");

        // Attempt direct DELETE via native SQL -> Must fail with DB trigger exception
        assertThatThrownBy(() -> {
            transactionTemplate.execute(status -> {
                entityManager.createNativeQuery("DELETE FROM points_ledger WHERE id = :id")
                        .setParameter("id", ledgerId)
                        .executeUpdate();
                return null;
            });
        }).hasMessageContaining("points_ledger entries are append-only");
    }

    @Test
    @DisplayName("3. Reward Catalog & Voucher Redemption: Points debited, voucher created and consumed")
    void testRewardCatalogAndVoucherLifecycle() {
        String phone = "96" + (10000000 + (int)(Math.random() * 89999999));
        var custResp = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Voucher Customer").phone(phone).build(),
                null, "TEST"
        );
        UUID customerId = custResp.getId();

        // Credit 1500 points
        loyaltyService.awardPoints(tenantId, customerId, 1500L, "EARN", "TOPUP", "1", "Seed points", null, null);

        // Fetch reward catalog
        List<RewardCatalogItemDto> catalog = loyaltyService.getCatalog(tenantId);
        assertThat(catalog).isNotEmpty();

        RewardCatalogItemDto voucherReward = catalog.stream()
                .filter(c -> "REW-CHIT-250".equals(c.getRewardCode()))
                .findFirst()
                .orElseThrow();
        assertThat(voucherReward.getPointsCost()).isEqualTo(500L);

        // Redeem voucher
        CustomerRewardVoucherDto voucher = loyaltyService.redeemReward(tenantId, customerId, voucherReward.getId());
        assertThat(voucher.getVoucherCode()).startsWith("REW-");
        assertThat(voucher.getStatus()).isEqualTo("ACTIVE");
        assertThat(voucher.getDiscountAmountPaise()).isEqualTo(25000L);

        // Balance must be debited by 500
        CustomerLoyaltyAccountDto account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(1000L);

        // Consume voucher at billing counter
        CustomerRewardVoucherDto consumed = loyaltyService.consumeVoucher(tenantId, voucher.getVoucherCode(), "BILL-INV-2026-999");
        assertThat(consumed.getStatus()).isEqualTo("REDEEMED");
        assertThat(consumed.getRedeemedBillRef()).isEqualTo("BILL-INV-2026-999");

        // Attempt to consume again -> Must fail
        assertThatThrownBy(() -> {
            loyaltyService.consumeVoucher(tenantId, voucher.getVoucherCode(), "BILL-INV-2026-999");
        }).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("4. Referral Tree & Auto-Qualification: First Chit instalment qualifies referral & rewards both")
    void testReferralTreeAndAutoQualification() {
        // 1. Create Referrer Customer A
        String phoneA = "95" + (10000000 + (int)(Math.random() * 89999999));
        var custA = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Referrer Arun").phone(phoneA).build(),
                null, "TEST"
        );
        String referralCodeA = custA.getReferralCode();
        assertThat(referralCodeA).isNotBlank();

        // 2. Create Referee Customer B using Customer A's referral code
        String phoneB = "94" + (10000000 + (int)(Math.random() * 89999999));
        var custB = customerService.createCustomer(
                CreateCustomerRequest.builder()
                        .name("Referee Bala")
                        .phone(phoneB)
                        .referredByCode(referralCodeA)
                        .build(),
                null, "TEST"
        );

        // Verify referral tree node is in REGISTERED status
        CustomerReferralSummaryDto summaryA = referralService.getReferralSummary(tenantId, custA.getId());
        assertThat(summaryA.getTotalReferredCount()).isEqualTo(1L);
        assertThat(summaryA.getQualifiedReferredCount()).isEqualTo(0L);

        // 3. Create Scheme Plan and Enrol Referee Customer B
        String planCode = "PLAN-REF-" + System.currentTimeMillis();
        var plan = schemeService.createSchemePlan(
                CreateSchemePlanRequest.builder()
                        .name("Referral Test Scheme")
                        .code(planCode)
                        .description("Test")
                        .planType("AMOUNT_FIXED")
                        .metal("GOLD")
                        .durationMonths(11)
                        .instalmentAmountPaise(200000L)
                        .minAmountPaise(100000L)
                        .maxAmountPaise(500000L)
                        .dueDayRule("JOIN_DATE_ANNIVERSARY")
                        .graceDays(5)
                        .bonusRule("PERCENTAGE")
                        .bonusValue(100L)
                        .maturityBenefitType("GOLD_WEIGHT")
                        .build()
        );

        var enrolment = schemeService.enrolCustomer(
                EnrolSchemeRequest.builder()
                        .schemePlanId(plan.getId())
                        .customerId(custB.getId())
                        .monthlyCommitmentPaise(200000L)
                        .build(),
                null, "TEST"
        );

        // 4. Record first instalment payment for Customer B
        schemeService.recordPayment(
                enrolment.getId(),
                RecordPaymentRequest.builder()
                        .instalmentNumber(1)
                        .amountPaise(200000L)
                        .paymentMode("UPI")
                        .build(),
                null, "TEST"
        );

        // 5. Verify Referral is now QUALIFIED and rewards are credited
        summaryA = referralService.getReferralSummary(tenantId, custA.getId());
        assertThat(summaryA.getQualifiedReferredCount()).isEqualTo(1L);
        assertThat(summaryA.getTotalPointsEarnedFromReferrals()).isEqualTo(250L);

        // Verify Customer A received 250 bonus points
        CustomerLoyaltyAccountDto accountA = loyaltyService.getAccountSummary(tenantId, custA.getId());
        assertThat(accountA.getTotalPointsBalance()).isGreaterThanOrEqualTo(250L);

        // Verify Customer B received welcome referral bonus + chit payment points
        CustomerLoyaltyAccountDto accountB = loyaltyService.getAccountSummary(tenantId, custB.getId());
        assertThat(accountB.getTotalPointsBalance()).isGreaterThanOrEqualTo(100L); // Referee bonus
    }

    @Test
    @DisplayName("5. Gamified Scratch Card: Issued on chit payment, reveals reward, credits wallet")
    void testGamifiedScratchCards() {
        String phone = "93" + (10000000 + (int)(Math.random() * 89999999));
        var cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Scratch Customer").phone(phone).build(),
                null, "TEST"
        );
        UUID customerId = cust.getId();

        // Issue scratch card
        var card = scratchCardService.issueScratchCard(
                tenantId, customerId, "TIMELY_INSTALMENT", "On-Time Bonus Card", 50L, 75L, 30
        );
        assertThat(card.getIsScratched()).isFalse();

        // Fetch customer scratch cards -> pointsReward must be hidden (0) before scratch
        var customerCards = scratchCardService.getCustomerScratchCards(tenantId, customerId);
        assertThat(customerCards).hasSize(1);
        assertThat(customerCards.get(0).getPointsReward()).isEqualTo(0L); // Hidden

        // Scratch card
        ScratchCardResultDto result = scratchCardService.scratchCard(tenantId, customerId, card.getId());
        assertThat(result.getPointsReward()).isBetween(50L, 75L);
        assertThat(result.getUpdatedTotalBalance()).isEqualTo(result.getPointsReward());

        // Check account summary
        CustomerLoyaltyAccountDto account = loyaltyService.getAccountSummary(tenantId, customerId);
        assertThat(account.getTotalPointsBalance()).isEqualTo(result.getPointsReward());
        assertThat(account.getUnscratchedCardsCount()).isEqualTo(0L);
    }
}
