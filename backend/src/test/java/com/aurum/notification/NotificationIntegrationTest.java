package com.aurum.notification;

import com.aurum.common.context.TenantContext;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.notification.api.NotificationDtos;
import com.aurum.notification.domain.CustomerNotificationPreference;
import com.aurum.notification.repo.CustomerNotificationPreferenceRepository;
import com.aurum.notification.repo.NotificationCampaignRepository;
import com.aurum.notification.repo.NotificationLogRepository;
import com.aurum.notification.service.NotificationService;
import com.aurum.scheme.domain.SchemeEnrolment;
import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import com.aurum.scheme.domain.SchemePlan;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.scheme.repo.SchemeInstalmentScheduleRepository;
import com.aurum.scheme.repo.SchemePlanRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class NotificationIntegrationTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationLogRepository logRepository;

    @Autowired
    private NotificationCampaignRepository campaignRepository;

    @Autowired
    private CustomerNotificationPreferenceRepository preferenceRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private SchemePlanRepository planRepository;

    @Autowired
    private SchemeEnrolmentRepository enrolmentRepository;

    @Autowired
    private SchemeInstalmentScheduleRepository scheduleRepository;

    private UUID tenantId;
    private Customer customer;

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

        customer = customerRepository.save(Customer.builder()
                .tenantId(tenantId)
                .customerCode("CUST-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Ananya Krishnan")
                .phone("9" + (System.currentTimeMillis() % 1000000000L))
                .email("ananya.k@example.com")
                .addressLine1("44 Pondy Bazaar, T Nagar")
                .referralCode("AURUM-" + UUID.randomUUID().toString().substring(0, 6))
                .build());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should send WhatsApp notification using template and substitute variables")
    void testDirectSendWithTemplateAndVariables() {
        NotificationDtos.DirectNotificationRequest req = NotificationDtos.DirectNotificationRequest.builder()
                .channel("WHATSAPP")
                .recipient(customer.getPhone())
                .customerId(customer.getId())
                .templateCode("PAYMENT_REMINDER_DUE")
                .language("en")
                .templateVariables(Map.of(
                        "customerName", customer.getName(),
                        "amount", "₹5,000",
                        "schemeName", "Swarna Nidhi",
                        "dueDate", "15-Oct-2026",
                        "payLink", "https://aurum.store/pay/SN-101",
                        "jewellerName", "Demo Jewellers"
                ))
                .build();

        NotificationDtos.NotificationLogResponse logResp = notificationService.sendNotification(tenantId, req);

        assertThat(logResp).isNotNull();
        assertThat(logResp.getDeliveryStatus()).isEqualTo("SENT");
        assertThat(logResp.getMessageBody()).contains("Ananya Krishnan");
        assertThat(logResp.getMessageBody()).contains("₹5,000");
        assertThat(logResp.getExternalMessageId()).startsWith("WA-MOCK-");
    }

    @Test
    @DisplayName("Should suppress notification when customer has opted out in preferences")
    void testCustomerPreferencesSuppression() {
        // Customer opts out of SMS
        preferenceRepository.save(CustomerNotificationPreference.builder()
                .tenantId(tenantId)
                .customerId(customer.getId())
                .allowSms(false)
                .allowWhatsapp(true)
                .build());

        NotificationDtos.DirectNotificationRequest req = NotificationDtos.DirectNotificationRequest.builder()
                .channel("SMS")
                .recipient(customer.getPhone())
                .customerId(customer.getId())
                .message("Flash Diwali Sale! Extra 5% off.")
                .build();

        NotificationDtos.NotificationLogResponse logResp = notificationService.sendNotification(tenantId, req);

        assertThat(logResp.getDeliveryStatus()).isEqualTo("SKIPPED");
        assertThat(logResp.getErrorReason()).contains("opted out");
    }

    @Test
    @DisplayName("Should render Tamil template when requested and fallback to English for unknown language")
    void testMultilingualTemplateFallback() {
        // 1. Tamil template
        NotificationDtos.DirectNotificationRequest taReq = NotificationDtos.DirectNotificationRequest.builder()
                .channel("WHATSAPP")
                .recipient(customer.getPhone())
                .customerId(customer.getId())
                .templateCode("PAYMENT_REMINDER_DUE")
                .language("ta")
                .templateVariables(Map.of(
                        "customerName", customer.getName(),
                        "amount", "₹5,000",
                        "dueDate", "15-Oct-2026",
                        "payLink", "https://aurum.store/pay",
                        "jewellerName", "Demo Jewellers"
                ))
                .build();

        NotificationDtos.NotificationLogResponse taResp = notificationService.sendNotification(tenantId, taReq);
        assertThat(taResp.getMessageBody()).contains("தங்க சேமிப்பு"); // Tamil characters

        // 2. Unknown language fallback (German -> English)
        NotificationDtos.DirectNotificationRequest deReq = NotificationDtos.DirectNotificationRequest.builder()
                .channel("WHATSAPP")
                .recipient(customer.getPhone())
                .customerId(customer.getId())
                .templateCode("PAYMENT_REMINDER_DUE")
                .language("de")
                .templateVariables(Map.of(
                        "customerName", customer.getName(),
                        "amount", "₹5,000",
                        "dueDate", "15-Oct-2026",
                        "payLink", "https://aurum.store/pay",
                        "jewellerName", "Demo Jewellers"
                ))
                .build();

        NotificationDtos.NotificationLogResponse deResp = notificationService.sendNotification(tenantId, deReq);
        assertThat(deResp.getMessageBody()).contains("monthly gold chit instalment");
    }

    @Test
    @DisplayName("Should create and execute broadcast campaign across audience")
    void testBroadcastCampaignExecution() {
        NotificationDtos.CampaignRequest req = NotificationDtos.CampaignRequest.builder()
                .title("Akshaya Tritiya Advance Booking")
                .channel("SMS")
                .targetAudience("ALL_CUSTOMERS")
                .messageBody("Dear {{customerName}}, book your Akshaya Tritiya gold coins today at zero making charge! - Demo Jewellers")
                .build();

        NotificationDtos.CampaignResponse campaign = notificationService.createCampaign(tenantId, req, UUID.randomUUID());

        assertThat(campaign.getStatus()).isEqualTo("COMPLETED");
        assertThat(campaign.getTotalRecipients()).isGreaterThanOrEqualTo(1);
        assertThat(campaign.getDeliveredCount()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("Should evaluate and dispatch daily payment reminders for upcoming due chit instalments")
    void testAutomatedPaymentRemindersEvaluation() {
        SchemePlan plan = planRepository.save(SchemePlan.builder()
                .tenantId(tenantId)
                .code("TEST-NOTIF-PLAN-" + UUID.randomUUID().toString().substring(0, 6))
                .name("Notification Test Plan")
                .planType("AMOUNT_FIXED")
                .metal("GOLD")
                .durationMonths(11)
                .minAmountPaise(500000L)
                .dueDayRule("JOIN_DATE_ANNIVERSARY")
                .graceDays(7)
                .active(true)
                .build());

        SchemeEnrolment enrolment = enrolmentRepository.save(SchemeEnrolment.builder()
                .tenantId(tenantId)
                .schemePlanId(plan.getId())
                .customerId(customer.getId())
                .enrolmentNumber("NOTIF-ACC-" + UUID.randomUUID().toString().substring(0, 6))
                .startDate(LocalDate.now())
                .maturityDate(LocalDate.now().plusMonths(11))
                .monthlyCommitmentPaise(500000L)
                .status("ACTIVE")
                .build());

        // Create schedule due tomorrow (within 3-day window)
        scheduleRepository.save(SchemeInstalmentSchedule.builder()
                .tenantId(tenantId)
                .enrolmentId(enrolment.getId())
                .instalmentNumber(2)
                .dueDate(LocalDate.now().plusDays(1))
                .gracePeriodEndDate(LocalDate.now().plusDays(8))
                .expectedAmountPaise(500000L)
                .status("PENDING")
                .build());

        int dispatched = notificationService.evaluateDailyPaymentReminders(tenantId);
        assertThat(dispatched).isGreaterThanOrEqualTo(1);
    }
}
