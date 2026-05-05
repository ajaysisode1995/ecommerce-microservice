package com.ecommerce.orderservice.event;

import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Consumes payment events from Kafka to update order status.
 * Uses @RetryableTopic for automatic retry with exponential backoff
 * and dead letter topic routing on exhaustion.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final OrderService orderService;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
            topics = KafkaTopics.PAYMENT_COMPLETED,
            groupId = "order-service-payment",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentCompleted(Map<String, Object> event) {
        String orderId   = (String) event.get("orderId");
        String paymentId = (String) event.get("paymentId");

        log.info("Received PAYMENT_COMPLETED event for orderId={}", orderId);

        try {
            orderService.handlePaymentCompleted(orderId, paymentId);
        } catch (Exception e) {
            log.error("Error handling PAYMENT_COMPLETED for orderId={}", orderId, e);
            throw e; // Trigger retry
        }
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
            topics = KafkaTopics.PAYMENT_FAILED,
            groupId = "order-service-payment",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentFailed(Map<String, Object> event) {
        String orderId = (String) event.get("orderId");
        log.warn("Received PAYMENT_FAILED event for orderId={}", orderId);

        try {
            orderService.handlePaymentFailed(orderId);
        } catch (Exception e) {
            log.error("Error handling PAYMENT_FAILED for orderId={}", orderId, e);
            throw e;
        }
    }
}