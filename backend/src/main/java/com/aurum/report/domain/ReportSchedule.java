package com.aurum.report.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_schedules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "report_code", nullable = false, length = 100)
    private String reportCode;

    @Column(name = "report_name", nullable = false)
    private String reportName;

    @Column(name = "frequency", nullable = false, length = 50)
    @Builder.Default
    private String frequency = "WEEKLY"; // DAILY, WEEKLY, MONTHLY

    @Column(name = "recipient_emails", nullable = false, length = 500)
    private String recipientEmails;

    @Column(name = "format", nullable = false, length = 20)
    @Builder.Default
    private String format = "PDF"; // PDF, CSV

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(name = "filter_params")
    private String filterParams;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @Column(name = "next_run_at")
    private Instant nextRunAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
