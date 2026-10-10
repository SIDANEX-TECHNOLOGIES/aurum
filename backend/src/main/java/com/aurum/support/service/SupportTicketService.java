package com.aurum.support.service;

import com.aurum.support.api.SupportDtos.*;
import com.aurum.support.domain.SupportTicket;
import com.aurum.support.domain.TicketMessage;
import com.aurum.support.repo.SupportTicketRepository;
import com.aurum.support.repo.TicketMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final TicketMessageRepository messageRepository;

    @Transactional
    public SupportTicketDto createTicket(UUID tenantId, CreateTicketRequest req) {
        String ticketNum = String.format("TKT-%d-%05d", Year.now().getValue(), (int)(Math.random() * 90000 + 10000));

        // SLA timer per priority
        Instant slaDue = switch (req.priority() != null ? req.priority().toUpperCase() : "MEDIUM") {
            case "URGENT" -> Instant.now().plus(4, ChronoUnit.HOURS);
            case "HIGH" -> Instant.now().plus(8, ChronoUnit.HOURS);
            case "LOW" -> Instant.now().plus(48, ChronoUnit.HOURS);
            default -> Instant.now().plus(24, ChronoUnit.HOURS);
        };

        SupportTicket ticket = SupportTicket.builder()
                .tenantId(tenantId)
                .ticketNumber(ticketNum)
                .customerId(req.customerId())
                .customerName(req.customerName())
                .customerPhone(req.customerPhone())
                .category(req.category() != null ? req.category() : "GENERAL")
                .priority(req.priority() != null ? req.priority() : "MEDIUM")
                .status("OPEN")
                .subject(req.subject())
                .description(req.description())
                .slaDueAt(slaDue)
                .build();

        ticket = ticketRepository.save(ticket);

        // Initial customer description as first message
        TicketMessage initialMsg = TicketMessage.builder()
                .tenantId(tenantId)
                .ticketId(ticket.getId())
                .senderType("CUSTOMER")
                .senderId(req.customerId() != null ? req.customerId() : ticket.getId())
                .senderName(req.customerName() != null ? req.customerName() : "Customer")
                .message(req.description())
                .build();
        messageRepository.save(initialMsg);

        return mapToDto(ticket, List.of(mapMessageDto(initialMsg)));
    }

    @Transactional
    public SupportTicketDto addMessage(UUID tenantId, UUID ticketId, String senderType, UUID senderId, String senderName, String message) {
        SupportTicket ticket = ticketRepository.findByTenantIdAndId(tenantId, ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + ticketId));

        TicketMessage msg = TicketMessage.builder()
                .tenantId(tenantId)
                .ticketId(ticketId)
                .senderType(senderType)
                .senderId(senderId)
                .senderName(senderName)
                .message(message)
                .build();
        messageRepository.save(msg);

        if ("STAFF".equalsIgnoreCase(senderType) && "OPEN".equalsIgnoreCase(ticket.getStatus())) {
            ticket.setStatus("IN_PROGRESS");
            ticketRepository.save(ticket);
        }

        return getTicket(tenantId, ticketId);
    }

    @Transactional
    public SupportTicketDto updateStatus(UUID tenantId, UUID ticketId, UpdateTicketStatusRequest req) {
        SupportTicket ticket = ticketRepository.findByTenantIdAndId(tenantId, ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + ticketId));

        if (req.status() != null) ticket.setStatus(req.status());
        if (req.assignedStaffId() != null) {
            ticket.setAssignedStaffId(req.assignedStaffId());
            ticket.setAssignedStaffName(req.assignedStaffName());
        }

        ticket = ticketRepository.save(ticket);
        return getTicket(tenantId, ticketId);
    }

    @Transactional
    public SupportTicketDto rateTicket(UUID tenantId, UUID ticketId, int rating) {
        SupportTicket ticket = ticketRepository.findByTenantIdAndId(tenantId, ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + ticketId));

        ticket.setSatisfactionRating(Math.max(1, Math.min(5, rating)));
        ticket = ticketRepository.save(ticket);
        return getTicket(tenantId, ticketId);
    }

    public SupportTicketDto getTicket(UUID tenantId, UUID ticketId) {
        SupportTicket ticket = ticketRepository.findByTenantIdAndId(tenantId, ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + ticketId));

        List<TicketMessageDto> msgs = messageRepository.findByTenantIdAndTicketIdOrderByCreatedAtAsc(tenantId, ticketId)
                .stream().map(this::mapMessageDto).toList();

        return mapToDto(ticket, msgs);
    }

    public Page<SupportTicketDto> listTickets(UUID tenantId, String status, Pageable pageable) {
        Page<SupportTicket> page = status != null && !status.isBlank() ?
                ticketRepository.findByTenantIdAndStatus(tenantId, status, pageable) :
                ticketRepository.findByTenantId(tenantId, pageable);

        return page.map(t -> mapToDto(t, null));
    }

    public List<SupportTicketDto> listCustomerTickets(UUID tenantId, UUID customerId) {
        return ticketRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).stream()
                .map(t -> mapToDto(t, null))
                .toList();
    }

    private SupportTicketDto mapToDto(SupportTicket t, List<TicketMessageDto> msgs) {
        return SupportTicketDto.builder()
                .id(t.getId())
                .ticketNumber(t.getTicketNumber())
                .customerId(t.getCustomerId())
                .customerName(t.getCustomerName())
                .customerPhone(t.getCustomerPhone())
                .category(t.getCategory())
                .priority(t.getPriority())
                .status(t.getStatus())
                .subject(t.getSubject())
                .description(t.getDescription())
                .assignedStaffId(t.getAssignedStaffId())
                .assignedStaffName(t.getAssignedStaffName())
                .slaDueAt(t.getSlaDueAt() != null ? t.getSlaDueAt().toString() : null)
                .satisfactionRating(t.getSatisfactionRating())
                .createdAt(t.getCreatedAt() != null ? t.getCreatedAt().toString() : null)
                .updatedAt(t.getUpdatedAt() != null ? t.getUpdatedAt().toString() : null)
                .messages(msgs != null ? msgs : List.of())
                .build();
    }

    private TicketMessageDto mapMessageDto(TicketMessage m) {
        return TicketMessageDto.builder()
                .id(m.getId())
                .senderType(m.getSenderType())
                .senderId(m.getSenderId())
                .senderName(m.getSenderName())
                .message(m.getMessage())
                .createdAt(m.getCreatedAt() != null ? m.getCreatedAt().toString() : null)
                .build();
    }
}
