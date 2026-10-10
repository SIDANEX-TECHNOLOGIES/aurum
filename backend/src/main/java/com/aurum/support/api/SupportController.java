package com.aurum.support.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.common.context.TenantContext;
import com.aurum.support.api.SupportDtos.*;
import com.aurum.support.service.FaqService;
import com.aurum.support.service.PrivacyService;
import com.aurum.support.service.SupportTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/support")
@RequiredArgsConstructor
public class SupportController {

    private final SupportTicketService ticketService;
    private final FaqService faqService;
    private final PrivacyService privacyService;

    // --- Support Tickets ---

    @PostMapping("/tickets")
    public ResponseEntity<ApiResponse<SupportTicketDto>> createTicket(@RequestBody CreateTicketRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(ticketService.createTicket(tenantId, request)));
    }

    @GetMapping("/tickets")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<SupportTicketDto>>> listTickets(
            @RequestParam(required = false) String status,
            Pageable pageable
    ) {
        UUID tenantId = TenantContext.getTenantId();
        Page<SupportTicketDto> page = ticketService.listTickets(tenantId, status, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(page)));
    }

    @GetMapping("/tickets/{id}")
    public ResponseEntity<ApiResponse<SupportTicketDto>> getTicket(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getTicket(tenantId, id)));
    }

    @PostMapping("/tickets/{id}/messages")
    public ResponseEntity<ApiResponse<SupportTicketDto>> replyToTicket(
            @PathVariable UUID id,
            @RequestBody ReplyTicketRequest request,
            @RequestParam(defaultValue = "STAFF") String senderType,
            @RequestParam(required = false) UUID senderId,
            @RequestParam(required = false) String senderName
    ) {
        UUID tenantId = TenantContext.getTenantId();
        UUID sId = senderId != null ? senderId : UUID.randomUUID();
        String sName = senderName != null ? senderName : ("STAFF".equals(senderType) ? "Staff Support" : "Customer");
        return ResponseEntity.ok(ApiResponse.ok(ticketService.addMessage(tenantId, id, senderType, sId, sName, request.message())));
    }

    @PatchMapping("/tickets/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'STAFF', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<SupportTicketDto>> updateTicketStatus(
            @PathVariable UUID id,
            @RequestBody UpdateTicketStatusRequest request
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(ticketService.updateStatus(tenantId, id, request)));
    }

    @PostMapping("/tickets/{id}/rate")
    public ResponseEntity<ApiResponse<SupportTicketDto>> rateTicket(
            @PathVariable UUID id,
            @RequestBody RateTicketRequest request
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(ticketService.rateTicket(tenantId, id, request.rating())));
    }

    @GetMapping("/customers/{customerId}/tickets")
    public ResponseEntity<ApiResponse<List<SupportTicketDto>>> listCustomerTickets(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(ticketService.listCustomerTickets(tenantId, customerId)));
    }

    // --- FAQs & Knowledge Base ---

    @GetMapping("/faqs")
    public ResponseEntity<ApiResponse<List<SupportFaqDto>>> listActiveFaqs() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(faqService.listActiveFaqs(tenantId)));
    }

    @GetMapping("/faqs/all")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<SupportFaqDto>>> listAllFaqs() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(faqService.listAllFaqs(tenantId)));
    }

    @PostMapping("/faqs")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<SupportFaqDto>> createFaq(@RequestBody CreateFaqRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(faqService.createFaq(tenantId, request)));
    }

    @DeleteMapping("/faqs/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> deleteFaq(@PathVariable UUID id) {
        UUID tenantId = TenantContext.getTenantId();
        faqService.deleteFaq(tenantId, id);
        return ResponseEntity.ok(ApiResponse.ok("FAQ deleted successfully"));
    }

    // --- Privacy & DPDP Act Data Rights ---

    @PostMapping("/privacy/requests")
    public ResponseEntity<ApiResponse<PrivacyDataRequestDto>> createPrivacyRequest(@RequestBody CreatePrivacyRequest request) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(privacyService.createRequest(tenantId, request)));
    }

    @GetMapping("/privacy/requests")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<PrivacyDataRequestDto>>> listPrivacyRequests() {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(privacyService.listRequests(tenantId)));
    }

    @GetMapping("/privacy/export/{customerId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> exportCustomerData(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(ApiResponse.ok(privacyService.exportCustomerData(tenantId, customerId)));
    }
}
