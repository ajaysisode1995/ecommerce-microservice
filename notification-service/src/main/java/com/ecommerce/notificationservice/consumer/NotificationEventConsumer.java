package com.ecommerce.notificationservice.consumer;

import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listens to ALL domain events and converts them to persisted notifications.
 * Each consumer method uses its own group + retryable topic for fault isolation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    // ── USER EVENTS ──────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_REGISTERED, groupId = "notification-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserRegistered(Map<String, Object> event) {
        log.info("Notification: USER_REGISTERED for userId={}", event.get("entityId"));
        notificationService.processNotificationEvent(
                withUserId(event, (String) event.get("entityId")), "USER_REGISTERED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_PASSWORD_RESET, groupId = "notification-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPasswordReset(Map<String, Object> event) {
        log.info("Notification: USER_PASSWORD_RESET for userId={}", event.get("entityId"));
        notificationService.processNotificationEvent(
                withUserId(event, (String) event.get("entityId")), "USER_PASSWORD_RESET");
    }

    // ── ORDER EVENTS ─────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "notification-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCreated(Map<String, Object> event) {
        log.info("Notification: ORDER_CREATED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "ORDER_CREATED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CONFIRMED, groupId = "notification-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderConfirmed(Map<String, Object> event) {
        log.info("Notification: ORDER_CONFIRMED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "ORDER_CONFIRMED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_SHIPPED, groupId = "notification-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderShipped(Map<String, Object> event) {
        log.info("Notification: ORDER_SHIPPED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "ORDER_SHIPPED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_DELIVERED, groupId = "notification-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderDelivered(Map<String, Object> event) {
        log.info("Notification: ORDER_DELIVERED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "ORDER_DELIVERED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CANCELLED, groupId = "notification-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCancelled(Map<String, Object> event) {
        log.info("Notification: ORDER_CANCELLED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "ORDER_CANCELLED");
    }

    // ── PAYMENT EVENTS ────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_COMPLETED, groupId = "notification-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentCompleted(Map<String, Object> event) {
        log.info("Notification: PAYMENT_COMPLETED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "PAYMENT_COMPLETED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_FAILED, groupId = "notification-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentFailed(Map<String, Object> event) {
        log.info("Notification: PAYMENT_FAILED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "PAYMENT_FAILED");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_REFUNDED, groupId = "notification-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentRefunded(Map<String, Object> event) {
        log.info("Notification: PAYMENT_REFUNDED for orderId={}", event.get("orderId"));
        notificationService.processNotificationEvent(event, "PAYMENT_REFUNDED");
    }

    // ── Helper ───────────────────────────────────────────────────

    private Map<String, Object> withUserId(Map<String, Object> event, String userId) {
        // Ensure "userId" key is consistently present for NotificationService
        java.util.Map<String, Object> enriched = new java.util.HashMap<>(event);
        enriched.put("userId", userId);
        return enriched;
    }
}