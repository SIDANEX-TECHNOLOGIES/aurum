package com.aurum.notification.api;

import com.aurum.common.context.TenantContext;
import com.aurum.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // --- Omnichannel Direct Dispatch ---
    @PostMapping("/send")
    public ResponseEntity<NotificationDtos.NotificationLogResponse> sendNotification(
            @Valid @RequestBody NotificationDtos.DirectNotificationRequest req
    ) {
        UUID tenantId = TenantContext.getTenantId();
        NotificationDtos.NotificationLogResponse resp = notificationService.sendNotification(tenantId, req);
        return ResponseEntity.ok(resp);
    }

    // --- Templates Management ---
    @GetMapping("/templates")
    public ResponseEntity<List<NotificationDtos.TemplateDto>> getTemplates() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(notificationService.getTemplates(tenantId));
    }

    @PostMapping("/templates")
    public ResponseEntity<NotificationDtos.TemplateDto> saveTemplate(
            @Valid @RequestBody NotificationDtos.TemplateDto dto
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(notificationService.saveTemplate(tenantId, dto));
    }

    // --- Campaigns & Broadcasts ---
    @GetMapping("/campaigns")
    public ResponseEntity<Page<NotificationDtos.CampaignResponse>> getCampaigns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(notificationService.getCampaigns(tenantId, PageRequest.of(page, size)));
    }

    @PostMapping("/campaigns")
    public ResponseEntity<NotificationDtos.CampaignResponse> createCampaign(
            @Valid @RequestBody NotificationDtos.CampaignRequest req,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getTenantId();
        UUID creatorId = auth != null && auth.getName() != null ? parseUuidSafe(auth.getName()) : null;
        return ResponseEntity.ok(notificationService.createCampaign(tenantId, req, creatorId));
    }

    // --- Automated Payment Reminders Manual Trigger ---
    @PostMapping("/reminders/trigger")
    public ResponseEntity<Map<String, Object>> triggerPaymentReminders() {
        UUID tenantId = TenantContext.getTenantId();
        int sent = notificationService.evaluateDailyPaymentReminders(tenantId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "remindersDispatched", sent,
                "message", "Daily payment reminders evaluated and dispatched"
        ));
    }

    // --- Delivery Audit Logs ---
    @GetMapping("/logs")
    public ResponseEntity<Page<NotificationDtos.NotificationLogResponse>> getLogs(
            @RequestParam(required = false) String channel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(notificationService.getLogs(tenantId, channel, PageRequest.of(page, size)));
    }

    // --- Customer Preferences (Customer App Self-Service) ---
    @GetMapping("/preferences")
    public ResponseEntity<NotificationDtos.CustomerPreferencesDto> getPreferences(Authentication auth) {
        UUID tenantId = TenantContext.getTenantId();
        UUID customerId = parseUuidSafe(auth.getName());
        return ResponseEntity.ok(notificationService.getCustomerPreferences(tenantId, customerId));
    }

    @PutMapping("/preferences")
    public ResponseEntity<NotificationDtos.CustomerPreferencesDto> updatePreferences(
            @RequestBody NotificationDtos.CustomerPreferencesDto dto,
            Authentication auth
    ) {
        UUID tenantId = TenantContext.getTenantId();
        UUID customerId = parseUuidSafe(auth.getName());
        return ResponseEntity.ok(notificationService.updateCustomerPreferences(tenantId, customerId, dto));
    }

    // --- In-App Notifications (Customer App Inbox) ---
    @GetMapping("/inbox")
    public ResponseEntity<List<NotificationDtos.InAppNotificationItem>> getInbox(Authentication auth) {
        UUID tenantId = TenantContext.getTenantId();
        UUID customerId = parseUuidSafe(auth.getName());
        return ResponseEntity.ok(notificationService.getInAppNotifications(tenantId, customerId));
    }

    @PatchMapping("/inbox/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        notificationService.markInAppNotificationAsRead(tenantId, id);
        return ResponseEntity.noContent().build();
    }

    private UUID parseUuidSafe(String val) {
        try {
            return UUID.fromString(val);
        } catch (Exception e) {
            return null;
        }
    }
}
