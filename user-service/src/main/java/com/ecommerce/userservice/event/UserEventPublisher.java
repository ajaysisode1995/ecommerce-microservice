package com.ecommerce.userservice.event;

import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.userservice.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Handles publishing of all user-related domain events to Kafka.
 * Uses async sending with callback logging for observability.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishUserRegistered(User user) {
        Map<String, Object> event = buildBaseEvent("USER_REGISTERED", user.getId().toString());
        event.put("email", user.getEmail());
        event.put("firstName", user.getFirstName());
        event.put("lastName", user.getLastName());
        event.put("phoneNumber", user.getPhoneNumber());

        publishEvent(KafkaTopics.USER_REGISTERED, user.getId().toString(), event);
        log.info("Published USER_REGISTERED event for userId={}", user.getId());
    }

    public void publishUserUpdated(User user) {
        Map<String, Object> event = buildBaseEvent("USER_UPDATED", user.getId().toString());
        event.put("email", user.getEmail());
        event.put("firstName", user.getFirstName());
        event.put("lastName", user.getLastName());
        event.put("phoneNumber", user.getPhoneNumber());

        publishEvent(KafkaTopics.USER_UPDATED, user.getId().toString(), event);
        log.info("Published USER_UPDATED event for userId={}", user.getId());
    }

    public void publishUserDeleted(UUID userId, String email) {
        Map<String, Object> event = buildBaseEvent("USER_DELETED", userId.toString());
        event.put("email", email);

        publishEvent(KafkaTopics.USER_DELETED, userId.toString(), event);
        log.info("Published USER_DELETED event for userId={}", userId);
    }

    public void publishPasswordResetRequested(User user, String resetToken, Instant tokenExpiresAt) {
        Map<String, Object> event = buildBaseEvent("USER_PASSWORD_RESET", user.getId().toString());
        event.put("email", user.getEmail());
        event.put("firstName", user.getFirstName());
        event.put("resetToken", resetToken);
        event.put("tokenExpiresAt", tokenExpiresAt.toString());

        publishEvent(KafkaTopics.USER_PASSWORD_RESET, user.getId().toString(), event);
        log.info("Published USER_PASSWORD_RESET event for userId={}", user.getId());
    }

    public void publishEmailVerified(UUID userId, String email) {
        Map<String, Object> event = buildBaseEvent("USER_EMAIL_VERIFIED", userId.toString());
        event.put("email", email);

        publishEvent(KafkaTopics.USER_EMAIL_VERIFIED, userId.toString(), event);
        log.info("Published USER_EMAIL_VERIFIED event for userId={}", userId);
    }

    private void publishEvent(String topic, String key, Map<String, Object> payload) {
        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(topic, key, payload);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event to topic={}, key={}, error={}",
                        topic, key, ex.getMessage(), ex);
            } else {
                log.debug("Event published to topic={}, partition={}, offset={}",
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }

    private Map<String, Object> buildBaseEvent(String eventType, String entityId) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventType", eventType);
        event.put("entityId", entityId);
        event.put("occurredAt", Instant.now().toString());
        event.put("sourceService", "user-service");
        event.put("version", 1);
        return event;
    }
}