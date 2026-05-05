package com.ecommerce.notificationservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * Persists every notification dispatched, enabling
 * inbox-style history, audit, and re-delivery support.
 */
@Entity
@Table(name = "notifications",
        indexes = {
                @Index(name = "idx_notif_user_id",    columnList = "user_id"),
                @Index(name = "idx_notif_status",      columnList = "status"),
                @Index(name = "idx_notif_channel",     columnList = "channel"),
                @Index(name = "idx_notif_created_at",  columnList = "created_at DESC")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private Channel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(name = "subject", length = 500)
    private String subject;

    @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 10)
    @Builder.Default
    private Priority priority = Priority.NORMAL;

    @Column(name = "source_event_type", length = 60)
    private String sourceEventType;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "retry_count")
    @Builder.Default
    private int retryCount = 0;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "read_at")
    private Instant readAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    public enum Channel    { EMAIL, SMS, PUSH, IN_APP }
    public enum NotificationStatus { PENDING, SENT, FAILED, READ }
    public enum Priority   { HIGH, NORMAL, LOW }
}