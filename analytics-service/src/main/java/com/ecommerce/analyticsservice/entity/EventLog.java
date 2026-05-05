package com.ecommerce.analyticsservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Immutable append-only event log for analytics.
 * Every domain event from every service is stored here for reporting,
 * funnel analysis, revenue tracking, and business intelligence.
 */
@Entity
@Table(name = "event_log",
        indexes = {
                @Index(name = "idx_elog_event_type",   columnList = "event_type"),
                @Index(name = "idx_elog_user_id",       columnList = "user_id"),
                @Index(name = "idx_elog_order_id",      columnList = "order_id"),
                @Index(name = "idx_elog_occurred_at",   columnList = "occurred_at DESC"),
                @Index(name = "idx_elog_source_service",columnList = "source_service")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class EventLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_id",      nullable = false, unique = true, length = 100)
    private String eventId;           // correlation / deduplication

    @Column(name = "event_type",    nullable = false, length = 60)
    private String eventType;

    @Column(name = "source_service",nullable = false, length = 40)
    private String sourceService;

    @Column(name = "user_id",  length = 36)
    private String userId;

    @Column(name = "order_id", length = 36)
    private String orderId;

    @Column(name = "payment_id", length = 36)
    private String paymentId;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "status", length = 40)
    private String status;

    @Column(name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;        // full JSON for ad-hoc queries

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @CreationTimestamp
    @Column(name = "ingested_at", updatable = false, nullable = false)
    private Instant ingestedAt;
}