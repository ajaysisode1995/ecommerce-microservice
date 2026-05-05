package com.ecommerce.emailservice.consumer;

import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.emailservice.service.EmailEventDispatcherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Central Kafka consumer for the Email Service.
 * Listens to all domain events that require email notifications
 * and delegates to EmailEventDispatcherService for composition.
 *
 * Uses @RetryableTopic for automatic retry with exponential backoff
 * and dead-letter topic (DLT) routing after exhaustion.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventConsumer {

    private final EmailEventDispatcherService dispatcher;

    // ── USER EVENTS ──────────────────────────────────────────────

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_REGISTERED, groupId = "email-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserRegistered(Map<String, Object> event) {
        String eventId = (String) event.get("eventId");
        log.info("Received USER_REGISTERED event, eventId={}", eventId);
        try {
            dispatcher.handleUserRegistered(event);
        } catch (Exception e) {
            log.error("Failed handling USER_REGISTERED eventId={}", eventId, e);
            throw e; // trigger retry
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.USER_PASSWORD_RESET, groupId = "email-service-users",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPasswordReset(Map<String, Object> event) {
        String eventId = (String) event.get("eventId");
        log.info("Received USER_PASSWORD_RESET event, eventId={}", eventId);
        try {
            dispatcher.handlePasswordReset(event);
        } catch (Exception e) {
            log.error("Failed handling USER_PASSWORD_RESET eventId={}", eventId, e);
            throw e;
        }
    }

    // ── ORDER EVENTS ─────────────────────────────────────────────

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "email-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCreated(Map<String, Object> event) {
        String orderId = (String) event.get("orderId");
        log.info("Received ORDER_CREATED event for orderId={}", orderId);
        try {
            dispatcher.handleOrderCreated(event);
        } catch (Exception e) {
            log.error("Failed handling ORDER_CREATED for orderId={}", orderId, e);
            throw e;
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_SHIPPED, groupId = "email-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderShipped(Map<String, Object> event) {
        String orderId = (String) event.get("orderId");
        log.info("Received ORDER_SHIPPED event for orderId={}", orderId);
        try {
            dispatcher.handleOrderShipped(event);
        } catch (Exception e) {
            log.error("Failed handling ORDER_SHIPPED for orderId={}", orderId, e);
            throw e;
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_DELIVERED, groupId = "email-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderDelivered(Map<String, Object> event) {
        log.info("Received ORDER_DELIVERED event for orderId={}", event.get("orderId"));
        try {
            dispatcher.handleOrderDelivered(event);
        } catch (Exception e) {
            log.error("Failed handling ORDER_DELIVERED", e);
            throw e;
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.ORDER_CANCELLED, groupId = "email-service-orders",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCancelled(Map<String, Object> event) {
        log.info("Received ORDER_CANCELLED event for orderId={}", event.get("orderId"));
        try {
            dispatcher.handleOrderCancelled(event);
        } catch (Exception e) {
            log.error("Failed handling ORDER_CANCELLED", e);
            throw e;
        }
    }

    // ── PAYMENT EVENTS ────────────────────────────────────────────

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_COMPLETED, groupId = "email-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentCompleted(Map<String, Object> event) {
        log.info("Received PAYMENT_COMPLETED event for orderId={}", event.get("orderId"));
        try {
            dispatcher.handlePaymentCompleted(event);
        } catch (Exception e) {
            log.error("Failed handling PAYMENT_COMPLETED", e);
            throw e;
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_FAILED, groupId = "email-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentFailed(Map<String, Object> event) {
        log.info("Received PAYMENT_FAILED event for orderId={}", event.get("orderId"));
        try {
            dispatcher.handlePaymentFailed(event);
        } catch (Exception e) {
            log.error("Failed handling PAYMENT_FAILED", e);
            throw e;
        }
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")
    @KafkaListener(topics = KafkaTopics.PAYMENT_REFUNDED, groupId = "email-service-payments",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentRefunded(Map<String, Object> event) {
        log.info("Received PAYMENT_REFUNDED event for orderId={}", event.get("orderId"));
        try {
            dispatcher.handlePaymentRefunded(event);
        } catch (Exception e) {
            log.error("Failed handling PAYMENT_REFUNDED", e);
            throw e;
        }
    }
}