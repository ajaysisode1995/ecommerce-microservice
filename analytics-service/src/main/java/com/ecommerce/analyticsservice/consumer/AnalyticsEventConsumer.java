package com.ecommerce.analyticsservice.consumer;

import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.analyticsservice.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Consumes ALL domain events from every service and writes
 * them into the analytics event log. Analytics is a pure
 * read/write consumer — it never publishes back to Kafka.
 *
 * Uses idempotency (eventId dedup) in AnalyticsService so
 * Kafka at-least-once delivery doesn't double-count metrics.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsEventConsumer {

    private final AnalyticsService analyticsService;

    // ── USER EVENTS ──────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_REGISTERED, groupId = "analytics-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserRegistered(Map<String, Object> event) {
        ingest(event, "USER_REGISTERED", "user-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_UPDATED, groupId = "analytics-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserUpdated(Map<String, Object> event) {
        ingest(event, "USER_UPDATED", "user-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_DELETED, groupId = "analytics-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserDeleted(Map<String, Object> event) {
        ingest(event, "USER_DELETED", "user-service");
    }

    // ── ORDER EVENTS ─────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "analytics-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCreated(Map<String, Object> event) {
        ingest(event, "ORDER_CREATED", "order-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CONFIRMED, groupId = "analytics-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderConfirmed(Map<String, Object> event) {
        ingest(event, "ORDER_CONFIRMED", "order-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_SHIPPED, groupId = "analytics-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderShipped(Map<String, Object> event) {
        ingest(event, "ORDER_SHIPPED", "order-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_DELIVERED, groupId = "analytics-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderDelivered(Map<String, Object> event) {
        ingest(event, "ORDER_DELIVERED", "order-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CANCELLED, groupId = "analytics-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCancelled(Map<String, Object> event) {
        ingest(event, "ORDER_CANCELLED", "order-service");
    }

    // ── PAYMENT EVENTS ────────────────────────────────────────────

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_INITIATED, groupId = "analytics-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentInitiated(Map<String, Object> event) {
        ingest(event, "PAYMENT_INITIATED", "payment-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_COMPLETED, groupId = "analytics-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentCompleted(Map<String, Object> event) {
        ingest(event, "PAYMENT_COMPLETED", "payment-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_FAILED, groupId = "analytics-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentFailed(Map<String, Object> event) {
        ingest(event, "PAYMENT_FAILED", "payment-service");
    }

    @RetryableTopic(attempts = "3", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_REFUNDED, groupId = "analytics-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentRefunded(Map<String, Object> event) {
        ingest(event, "PAYMENT_REFUNDED", "payment-service");
    }

    // ── Helper ───────────────────────────────────────────────────

    private void ingest(Map<String, Object> event, String eventType, String sourceService) {
        try {
            analyticsService.ingestEvent(event, eventType, sourceService);
        } catch (Exception e) {
            log.error("Failed to ingest analytics event type={}, error={}", eventType, e.getMessage(), e);
            throw e; // trigger @RetryableTopic retry
        }
    }
}