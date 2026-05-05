package com.ecommerce.notificationservice.service;

import com.ecommerce.notificationservice.dto.NotificationDtos;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /**
     * Persists and dispatches a notification from a Kafka event payload.
     * Supports all channels: EMAIL, SMS, PUSH, IN_APP.
     */
    @Transactional
    public void processNotificationEvent(Map<String, Object> event, String sourceEventType) {
        String userId  = (String) event.get("userId");
        String channel = (String) event.getOrDefault("channel", "IN_APP");

        Notification notification = Notification.builder()
                .userId(userId)
                .channel(Notification.Channel.valueOf(channel))
                .subject(buildSubject(sourceEventType, event))
                .body(buildBody(sourceEventType, event))
                .priority(resolvePriority(sourceEventType))
                .sourceEventType(sourceEventType)
                .correlationId((String) event.get("eventId"))
                .status(Notification.NotificationStatus.PENDING)
                .build();

        Notification saved = notificationRepository.save(notification);

        // Dispatch to the right channel handler
        boolean dispatched = dispatchToChannel(saved, event);

        saved.setStatus(dispatched ? Notification.NotificationStatus.SENT : Notification.NotificationStatus.FAILED);
        if (dispatched) saved.setSentAt(Instant.now());
        notificationRepository.save(saved);

        log.info("Notification {} for userId={}, channel={}, eventType={}",
                dispatched ? "SENT" : "FAILED", userId, channel, sourceEventType);
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationResponse> getUserNotifications(String userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.UnreadCountResponse getUnreadCount(String userId) {
        long count = notificationRepository.countByUserIdAndStatus(userId, Notification.NotificationStatus.SENT);
        return NotificationDtos.UnreadCountResponse.builder()
                .userId(userId)
                .unreadCount(count)
                .build();
    }

    @Transactional
    public void markAsRead(UUID notificationId, String userId) {
        int updated = notificationRepository.markAsRead(notificationId, userId, Instant.now());
        if (updated == 0) {
            log.warn("Notification not found or already read: id={}, userId={}", notificationId, userId);
        }
    }

    @Transactional
    public int markAllAsRead(String userId) {
        int updated = notificationRepository.markAllAsRead(userId, Instant.now());
        log.info("Marked {} notifications as read for userId={}", updated, userId);
        return updated;
    }

    // ── Channel Dispatch ────────────────────────────────────────

    private boolean dispatchToChannel(Notification notification, Map<String, Object> event) {
        return switch (notification.getChannel()) {
            case EMAIL  -> handleEmailChannel(notification, event);
            case SMS    -> handleSmsChannel(notification, event);
            case PUSH   -> handlePushChannel(notification, event);
            case IN_APP -> true; // In-app: just persist to DB, client polls via REST
        };
    }

    private boolean handleEmailChannel(Notification notification, Map<String, Object> event) {
        // Email channel is handled by email-service via Kafka topics.
        // Notification-service stores the record; email-service does actual sending.
        log.debug("Email channel notification stored, email-service handles delivery. notifId={}", notification.getId());
        return true;
    }

    private boolean handleSmsChannel(Notification notification, Map<String, Object> event) {
        // Production: integrate with Twilio / AWS SNS here
        log.info("SMS dispatch (stub) for userId={}: {}", notification.getUserId(), notification.getBody());
        return true;
    }

    private boolean handlePushChannel(Notification notification, Map<String, Object> event) {
        // Production: integrate with Firebase FCM / APNs here
        log.info("Push notification dispatch (stub) for userId={}: {}", notification.getUserId(), notification.getSubject());
        return true;
    }

    // ── Content Builders ────────────────────────────────────────

    private String buildSubject(String eventType, Map<String, Object> event) {
        return switch (eventType) {
            case "USER_REGISTERED"  -> "Welcome! Verify your email";
            case "USER_PASSWORD_RESET" -> "Password Reset Requested";
            case "ORDER_CREATED"    -> "Order Confirmed #" + shorten(event.get("orderId"));
            case "ORDER_CONFIRMED"  -> "Order is being processed #" + shorten(event.get("orderId"));
            case "ORDER_SHIPPED"    -> "Your order has shipped! #" + shorten(event.get("orderId"));
            case "ORDER_DELIVERED"  -> "Order Delivered #" + shorten(event.get("orderId"));
            case "ORDER_CANCELLED"  -> "Order Cancelled #" + shorten(event.get("orderId"));
            case "PAYMENT_COMPLETED"-> "Payment Successful";
            case "PAYMENT_FAILED"   -> "Payment Failed - Action Required";
            case "PAYMENT_REFUNDED" -> "Refund Processed";
            default -> "Notification from E-Commerce";
        };
    }

    private String buildBody(String eventType, Map<String, Object> event) {
        return switch (eventType) {
            case "USER_REGISTERED"  -> "Your account has been created. Please verify your email to get started.";
            case "USER_PASSWORD_RESET" -> "A password reset was requested for your account.";
            case "ORDER_CREATED"    -> String.format("Your order %s has been placed. Total: %s %s",
                    event.get("orderId"), event.get("currency"), event.get("totalAmount"));
            case "ORDER_SHIPPED"    -> String.format("Order %s has shipped and is on its way!", event.get("orderId"));
            case "ORDER_DELIVERED"  -> String.format("Order %s has been delivered. Enjoy!", event.get("orderId"));
            case "ORDER_CANCELLED"  -> String.format("Order %s was cancelled. Reason: %s",
                    event.get("orderId"), event.getOrDefault("reason", "N/A"));
            case "PAYMENT_COMPLETED"-> String.format("Payment of %s %s confirmed. Txn: %s",
                    event.get("currency"), event.get("amount"), event.get("transactionId"));
            case "PAYMENT_FAILED"   -> "Your payment could not be processed. Please retry.";
            case "PAYMENT_REFUNDED" -> String.format("Refund of %s %s has been processed.",
                    event.get("currency"), event.get("refundAmount"));
            default -> "You have a new notification.";
        };
    }

    private Notification.Priority resolvePriority(String eventType) {
        return switch (eventType) {
            case "PAYMENT_FAILED", "ORDER_CANCELLED" -> Notification.Priority.HIGH;
            case "ORDER_CREATED",  "PAYMENT_COMPLETED" -> Notification.Priority.NORMAL;
            default -> Notification.Priority.LOW;
        };
    }

    private String shorten(Object id) {
        if (id == null) return "N/A";
        String s = id.toString();
        return s.length() > 8 ? s.substring(0, 8).toUpperCase() : s.toUpperCase();
    }

    private NotificationDtos.NotificationResponse toResponse(Notification n) {
        return NotificationDtos.NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .channel(n.getChannel())
                .status(n.getStatus())
                .subject(n.getSubject())
                .body(n.getBody())
                .priority(n.getPriority())
                .sourceEventType(n.getSourceEventType())
                .isRead(n.getStatus() == Notification.NotificationStatus.READ)
                .createdAt(n.getCreatedAt())
                .sentAt(n.getSentAt())
                .readAt(n.getReadAt())
                .build();
    }
}