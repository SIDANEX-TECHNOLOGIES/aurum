package com.aurum.notification.service;

import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.notification.adapter.*;
import com.aurum.notification.api.NotificationDtos;
import com.aurum.notification.domain.*;
import com.aurum.notification.repo.*;
import com.aurum.scheme.domain.SchemeEnrolment;
import com.aurum.scheme.domain.SchemeInstalmentSchedule;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.scheme.repo.SchemeInstalmentScheduleRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationTemplateRepository templateRepository;
    private final CustomerNotificationPreferenceRepository preferenceRepository;
    private final NotificationCampaignRepository campaignRepository;
    private final NotificationLogRepository logRepository;
    private final CustomerRepository customerRepository;
    private final SchemeEnrolmentRepository enrolmentRepository;
    private final SchemeInstalmentScheduleRepository scheduleRepository;
    private final TenantRepository tenantRepository;

    private final SmsSender smsSender;
    private final WhatsAppSender whatsAppSender;
    private final EmailSender emailSender;
    private final PushSender pushSender;

    @Transactional
    public NotificationDtos.NotificationLogResponse sendNotification(UUID tenantId, NotificationDtos.DirectNotificationRequest req) {
        String channel = req.getChannel().toUpperCase();
        String destination = req.getRecipient();
        UUID customerId = req.getCustomerId();

        // 1. Check Customer Preferences (if customerId provided)
        CustomerNotificationPreference pref = null;
        if (customerId != null) {
            pref = preferenceRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                    .orElseGet(() -> preferenceRepository.save(CustomerNotificationPreference.builder()
                            .tenantId(tenantId)
                            .customerId(customerId)
                            .build()));

            boolean allowed = switch (channel) {
                case "SMS" -> pref.isAllowSms();
                case "WHATSAPP" -> pref.isAllowWhatsapp();
                case "PUSH" -> pref.isAllowPush();
                case "EMAIL" -> pref.isAllowEmail();
                default -> true;
            };

            if (!allowed) {
                log.info("Notification suppressed: customer {} opted out of channel {}", customerId, channel);
                NotificationLog suppressedLog = NotificationLog.builder()
                        .tenantId(tenantId)
                        .customerId(customerId)
                        .recipientDestination(destination)
                        .channel(channel)
                        .templateCode(req.getTemplateCode())
                        .title(req.getTitle())
                        .messageBody(req.getMessage() != null ? req.getMessage() : "Opted out message")
                        .deliveryStatus("SKIPPED")
                        .errorReason("Channel opted out in customer preferences")
                        .build();
                suppressedLog = logRepository.save(suppressedLog);
                return mapToLogResponse(suppressedLog);
            }
        }

        // 2. Resolve Language
        String lang = req.getLanguage();
        if (lang == null || lang.isBlank()) {
            lang = (pref != null && pref.getPreferredLanguage() != null) ? pref.getPreferredLanguage() : "en";
        }

        // 3. Resolve Template Body & Title
        String body = req.getMessage();
        String title = req.getTitle();

        if (req.getTemplateCode() != null && !req.getTemplateCode().isBlank()) {
            Optional<NotificationTemplate> templateOpt = templateRepository
                    .findByTenantIdAndTemplateCodeAndChannelAndLanguage(tenantId, req.getTemplateCode(), channel, lang);

            if (templateOpt.isEmpty()) {
                // Fallback to English or any channel template
                templateOpt = templateRepository.findFirstByTenantIdAndTemplateCodeAndChannel(tenantId, req.getTemplateCode(), channel);
            }

            if (templateOpt.isPresent()) {
                NotificationTemplate tmpl = templateOpt.get();
                if (title == null || title.isBlank()) {
                    title = tmpl.getTitle();
                }
                body = renderTemplate(tmpl.getBodyTemplate(), req.getTemplateVariables());
            }
        }

        if (body == null || body.isBlank()) {
            body = "Notification from AURUM Store";
        }

        // 4. Dispatch to Channel Adapter
        SendResult result = switch (channel) {
            case "SMS" -> smsSender.sendSms(destination, body);
            case "WHATSAPP" -> whatsAppSender.sendWhatsApp(destination, body, req.getTemplateCode());
            case "EMAIL" -> emailSender.sendEmail(destination, title != null ? title : "Update from Jeweller", body);
            case "PUSH" -> pushSender.sendPush(destination, title != null ? title : "Jeweller Alert", body, req.getTemplateVariables());
            case "IN_APP" -> SendResult.success("INAPP-" + UUID.randomUUID().toString().substring(0, 8));
            default -> SendResult.failure("Unknown channel: " + channel);
        };

        // 5. Record Delivery Audit Log
        NotificationLog auditLog = NotificationLog.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .recipientDestination(destination)
                .channel(channel)
                .templateCode(req.getTemplateCode())
                .title(title)
                .messageBody(body)
                .deliveryStatus(result.isSuccess() ? "SENT" : "FAILED")
                .externalMessageId(result.getExternalMessageId())
                .errorReason(result.getErrorReason())
                .build();
        auditLog = logRepository.save(auditLog);

        return mapToLogResponse(auditLog);
    }

    private String renderTemplate(String template, Map<String, String> vars) {
        if (template == null) return "";
        if (vars == null || vars.isEmpty()) return template;

        String rendered = template;
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            rendered = rendered.replace("{{" + entry.getKey() + "}}", entry.getValue() != null ? entry.getValue() : "");
        }
        return rendered;
    }

    // --- Campaign Engine ---

    @Transactional
    public NotificationDtos.CampaignResponse createCampaign(UUID tenantId, NotificationDtos.CampaignRequest req, UUID creatorId) {
        NotificationCampaign campaign = NotificationCampaign.builder()
                .tenantId(tenantId)
                .title(req.getTitle())
                .channel(req.getChannel().toUpperCase())
                .targetAudience(req.getTargetAudience().toUpperCase())
                .messageBody(req.getMessageBody())
                .scheduledAt(req.getScheduledAt())
                .status(req.getScheduledAt() == null || req.getScheduledAt().isBefore(OffsetDateTime.now()) ? "PROCESSING" : "SCHEDULED")
                .createdBy(creatorId)
                .build();
        campaign = campaignRepository.save(campaign);

        if ("PROCESSING".equals(campaign.getStatus())) {
            executeCampaign(tenantId, campaign.getId());
        }

        return mapToCampaignResponse(campaign);
    }

    @Transactional
    public void executeCampaign(UUID tenantId, UUID campaignId) {
        NotificationCampaign campaign = campaignRepository.findByTenantIdAndId(tenantId, campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found"));

        List<Customer> targetCustomers = switch (campaign.getTargetAudience()) {
            case "ALL_CUSTOMERS", "HIGH_NET_WORTH" -> customerRepository.findByTenantId(tenantId);
            default -> customerRepository.findByTenantId(tenantId);
        };

        int delivered = 0;
        int failed = 0;

        for (Customer c : targetCustomers) {
            String destination = "EMAIL".equalsIgnoreCase(campaign.getChannel()) ? (c.getEmail() != null ? c.getEmail() : c.getPhone()) : c.getPhone();
            if (destination == null || destination.isBlank()) {
                failed++;
                continue;
            }

            Map<String, String> vars = Map.of(
                    "customerName", c.getName(),
                    "customerCode", c.getCustomerCode() != null ? c.getCustomerCode() : ""
            );
            String renderedBody = renderTemplate(campaign.getMessageBody(), vars);

            NotificationDtos.DirectNotificationRequest sendReq = NotificationDtos.DirectNotificationRequest.builder()
                    .channel(campaign.getChannel())
                    .recipient(destination)
                    .customerId(c.getId())
                    .title(campaign.getTitle())
                    .message(renderedBody)
                    .build();

            try {
                NotificationDtos.NotificationLogResponse logResp = sendNotification(tenantId, sendReq);
                if ("SENT".equalsIgnoreCase(logResp.getDeliveryStatus()) || "DELIVERED".equalsIgnoreCase(logResp.getDeliveryStatus())) {
                    delivered++;
                } else {
                    failed++;
                }
            } catch (Exception e) {
                log.warn("Campaign recipient delivery failed for {}: {}", destination, e.getMessage());
                failed++;
            }
        }

        campaign.setStatus("COMPLETED");
        campaign.setSentAt(OffsetDateTime.now());
        campaign.setTotalRecipients(targetCustomers.size());
        campaign.setDeliveredCount(delivered);
        campaign.setFailedCount(failed);
        campaignRepository.save(campaign);
    }

    // --- Automated Daily Payment Reminders Worker ---

    @Transactional
    public int evaluateDailyPaymentReminders(UUID tenantId) {
        LocalDate today = LocalDate.now();
        LocalDate threeDaysAhead = today.plusDays(3);

        List<SchemeInstalmentSchedule> dueSoon = scheduleRepository.findPendingDueBetween(tenantId, today, threeDaysAhead);
        int sentCount = 0;

        Tenant tenant = tenantRepository.findById(tenantId).orElse(null);
        String jewellerName = tenant != null ? tenant.getName() : "Jeweller";

        for (SchemeInstalmentSchedule s : dueSoon) {
            Optional<SchemeEnrolment> enrolmentOpt = enrolmentRepository.findById(s.getEnrolmentId());
            if (enrolmentOpt.isEmpty()) continue;

            SchemeEnrolment enrolment = enrolmentOpt.get();
            Optional<Customer> customerOpt = customerRepository.findById(enrolment.getCustomerId());
            if (customerOpt.isEmpty()) continue;

            Customer customer = customerOpt.get();

            long amountRupees = s.getExpectedAmountPaise() / 100;
            Map<String, String> vars = Map.of(
                    "customerName", customer.getName(),
                    "amount", "₹" + amountRupees,
                    "schemeName", "Gold Chit Plan",
                    "dueDate", s.getDueDate().toString(),
                    "payLink", "https://aurum.store/pay/" + enrolment.getEnrolmentNumber(),
                    "jewellerName", jewellerName
            );

            NotificationDtos.DirectNotificationRequest reminderReq = NotificationDtos.DirectNotificationRequest.builder()
                    .channel("WHATSAPP")
                    .recipient(customer.getPhone())
                    .customerId(customer.getId())
                    .templateCode("PAYMENT_REMINDER_DUE")
                    .templateVariables(vars)
                    .build();

            try {
                sendNotification(tenantId, reminderReq);
                sentCount++;
            } catch (Exception e) {
                log.warn("Reminder dispatch failed for customer {}: {}", customer.getPhone(), e.getMessage());
            }
        }

        log.info("Daily payment reminder worker completed: {} reminders dispatched for tenant {}", sentCount, tenantId);
        return sentCount;
    }

    @Scheduled(cron = "0 0 9 * * *") // Daily at 9:00 AM IST
    public void runDailyRemindersForAllTenants() {
        List<Tenant> tenants = tenantRepository.findAll();
        for (Tenant t : tenants) {
            try {
                evaluateDailyPaymentReminders(t.getId());
            } catch (Exception e) {
                log.warn("Automated reminder execution error for tenant {}: {}", t.getCode(), e.getMessage());
            }
        }
    }

    // --- Templates & Preferences Management ---

    @Transactional(readOnly = true)
    public List<NotificationDtos.TemplateDto> getTemplates(UUID tenantId) {
        return templateRepository.findByTenantIdOrderByTemplateCodeAscLanguageAsc(tenantId)
                .stream()
                .map(this::mapToTemplateDto)
                .toList();
    }

    @Transactional
    public NotificationDtos.TemplateDto saveTemplate(UUID tenantId, NotificationDtos.TemplateDto dto) {
        NotificationTemplate template = (dto.getId() != null)
                ? templateRepository.findById(dto.getId()).orElse(new NotificationTemplate())
                : new NotificationTemplate();

        template.setTenantId(tenantId);
        template.setTemplateCode(dto.getTemplateCode().toUpperCase());
        template.setChannel(dto.getChannel().toUpperCase());
        template.setLanguage(dto.getLanguage() != null ? dto.getLanguage().toLowerCase() : "en");
        template.setTitle(dto.getTitle());
        template.setBodyTemplate(dto.getBodyTemplate());
        template.setMetaVariables(dto.getMetaVariables());
        template.setActive(dto.isActive());

        template = templateRepository.save(template);
        return mapToTemplateDto(template);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.CustomerPreferencesDto getCustomerPreferences(UUID tenantId, UUID customerId) {
        CustomerNotificationPreference pref = preferenceRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseGet(() -> CustomerNotificationPreference.builder()
                        .tenantId(tenantId)
                        .customerId(customerId)
                        .allowSms(true)
                        .allowWhatsapp(true)
                        .allowPush(true)
                        .allowEmail(true)
                        .preferredLanguage("en")
                        .build());
        return mapToPreferencesDto(pref);
    }

    @Transactional
    public NotificationDtos.CustomerPreferencesDto updateCustomerPreferences(
            UUID tenantId, UUID customerId, NotificationDtos.CustomerPreferencesDto dto
    ) {
        CustomerNotificationPreference pref = preferenceRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseGet(() -> CustomerNotificationPreference.builder()
                        .tenantId(tenantId)
                        .customerId(customerId)
                        .build());

        pref.setAllowSms(dto.isAllowSms());
        pref.setAllowWhatsapp(dto.isAllowWhatsapp());
        pref.setAllowPush(dto.isAllowPush());
        pref.setAllowEmail(dto.isAllowEmail());
        if (dto.getPreferredLanguage() != null) {
            pref.setPreferredLanguage(dto.getPreferredLanguage());
        }

        pref = preferenceRepository.save(pref);
        return mapToPreferencesDto(pref);
    }

    // --- In-App Customer Notifications ---

    @Transactional(readOnly = true)
    public List<NotificationDtos.InAppNotificationItem> getInAppNotifications(UUID tenantId, UUID customerId) {
        return logRepository.findByTenantIdAndCustomerIdAndChannelOrderByCreatedAtDesc(tenantId, customerId, "IN_APP")
                .stream()
                .map(l -> NotificationDtos.InAppNotificationItem.builder()
                        .id(l.getId())
                        .title(l.getTitle() != null ? l.getTitle() : "Notification")
                        .message(l.getMessageBody())
                        .read(l.getReadAt() != null)
                        .createdAt(l.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public void markInAppNotificationAsRead(UUID tenantId, UUID logId) {
        logRepository.findById(logId).ifPresent(l -> {
            if (l.getTenantId().equals(tenantId)) {
                l.setReadAt(OffsetDateTime.now());
                logRepository.save(l);
            }
        });
    }

    // --- Audit Logs & Campaign Listings ---

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationLogResponse> getLogs(UUID tenantId, String channel, Pageable pageable) {
        Page<NotificationLog> page = (channel != null && !channel.equalsIgnoreCase("ALL"))
                ? logRepository.findByTenantIdAndChannelOrderByCreatedAtDesc(tenantId, channel.toUpperCase(), pageable)
                : logRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return page.map(this::mapToLogResponse);
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.CampaignResponse> getCampaigns(UUID tenantId, Pageable pageable) {
        return campaignRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable)
                .map(this::mapToCampaignResponse);
    }

    // --- Mappers ---

    private NotificationDtos.NotificationLogResponse mapToLogResponse(NotificationLog l) {
        return NotificationDtos.NotificationLogResponse.builder()
                .id(l.getId())
                .customerId(l.getCustomerId())
                .recipientDestination(l.getRecipientDestination())
                .channel(l.getChannel())
                .templateCode(l.getTemplateCode())
                .title(l.getTitle())
                .messageBody(l.getMessageBody())
                .deliveryStatus(l.getDeliveryStatus())
                .externalMessageId(l.getExternalMessageId())
                .errorReason(l.getErrorReason())
                .readAt(l.getReadAt())
                .createdAt(l.getCreatedAt())
                .build();
    }

    private NotificationDtos.CampaignResponse mapToCampaignResponse(NotificationCampaign c) {
        return NotificationDtos.CampaignResponse.builder()
                .id(c.getId())
                .title(c.getTitle())
                .channel(c.getChannel())
                .targetAudience(c.getTargetAudience())
                .messageBody(c.getMessageBody())
                .status(c.getStatus())
                .scheduledAt(c.getScheduledAt())
                .sentAt(c.getSentAt())
                .totalRecipients(c.getTotalRecipients())
                .deliveredCount(c.getDeliveredCount())
                .failedCount(c.getFailedCount())
                .createdAt(c.getCreatedAt())
                .build();
    }

    private NotificationDtos.TemplateDto mapToTemplateDto(NotificationTemplate t) {
        return NotificationDtos.TemplateDto.builder()
                .id(t.getId())
                .templateCode(t.getTemplateCode())
                .channel(t.getChannel())
                .language(t.getLanguage())
                .title(t.getTitle())
                .bodyTemplate(t.getBodyTemplate())
                .metaVariables(t.getMetaVariables())
                .active(t.isActive())
                .build();
    }

    private NotificationDtos.CustomerPreferencesDto mapToPreferencesDto(CustomerNotificationPreference p) {
        return NotificationDtos.CustomerPreferencesDto.builder()
                .allowSms(p.isAllowSms())
                .allowWhatsapp(p.isAllowWhatsapp())
                .allowPush(p.isAllowPush())
                .allowEmail(p.isAllowEmail())
                .preferredLanguage(p.getPreferredLanguage())
                .build();
    }
}
