package com.ecommerce.paymentservice.service;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.paymentservice.dto.PaymentDtos;
import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public PaymentDtos.PaymentResponse initiatePayment(PaymentDtos.InitiatePaymentRequest request) {
        log.info("Initiating payment for orderId={}, amount={}", request.getOrderId(), request.getAmount());

        // Idempotency check: prevent duplicate payments for the same order
        paymentRepository.findByOrderIdAndStatusNot(request.getOrderId(), Payment.PaymentStatus.FAILED)
                .ifPresent(existingPayment -> {
                    throw new BusinessException(
                            "Payment already exists for orderId: " + request.getOrderId(),
                            "DUPLICATE_PAYMENT",
                            HttpStatus.CONFLICT);
                });

        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .userEmail(request.getUserEmail())
                .amount(request.getAmount())
                .currency(request.getCurrency() != null ? request.getCurrency() : "USD")
                .method(Payment.PaymentMethod.valueOf(request.getPaymentMethod()))
                .status(Payment.PaymentStatus.PENDING)
                .build();

        Payment saved = paymentRepository.save(payment);

        // Publish initiated event
        publishPaymentEvent(KafkaTopics.PAYMENT_INITIATED, "PAYMENT_INITIATED", saved, Map.of());

        log.info("Payment initiated paymentId={}", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public PaymentDtos.PaymentResponse processPayment(UUID paymentId) {
        Payment payment = findPayment(paymentId);

        if (payment.getStatus() != Payment.PaymentStatus.PENDING) {
            throw new BusinessException("Payment not in PENDING state", "INVALID_PAYMENT_STATE",
                    HttpStatus.BAD_REQUEST);
        }

        payment.setStatus(Payment.PaymentStatus.PROCESSING);
        paymentRepository.save(payment);

        // Simulate gateway call - in production, call actual payment gateway
        boolean gatewaySuccess = simulateGatewayCall(payment);

        if (gatewaySuccess) {
            payment.setStatus(Payment.PaymentStatus.COMPLETED);
            payment.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            payment.setGatewayReference("GW-REF-" + System.currentTimeMillis());
            payment.setCompletedAt(Instant.now());
            Payment saved = paymentRepository.save(payment);

            publishPaymentEvent(KafkaTopics.PAYMENT_COMPLETED, "PAYMENT_COMPLETED", saved, Map.of());
            log.info("Payment COMPLETED paymentId={}, transactionId={}", paymentId, payment.getTransactionId());
            return toResponse(saved);
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailureReason("Gateway declined the transaction");
            Payment saved = paymentRepository.save(payment);

            publishPaymentEvent(KafkaTopics.PAYMENT_FAILED, "PAYMENT_FAILED", saved,
                    Map.of("errorCode", "GATEWAY_DECLINED", "reason", "Insufficient funds"));
            log.warn("Payment FAILED paymentId={}", paymentId);
            return toResponse(saved);
        }
    }

    @Transactional
    public PaymentDtos.PaymentResponse refundPayment(UUID paymentId, BigDecimal refundAmount) {
        Payment payment = findPayment(paymentId);

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new BusinessException("Only completed payments can be refunded",
                    "INVALID_PAYMENT_STATE", HttpStatus.BAD_REQUEST);
        }

        if (refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new BusinessException("Refund amount cannot exceed payment amount",
                    "INVALID_REFUND_AMOUNT", HttpStatus.BAD_REQUEST);
        }

        boolean fullRefund = refundAmount.compareTo(payment.getAmount()) == 0;
        payment.setStatus(fullRefund ? Payment.PaymentStatus.REFUNDED : Payment.PaymentStatus.PARTIALLY_REFUNDED);
        payment.setRefundAmount(refundAmount);
        payment.setRefundTransactionId("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        Payment saved = paymentRepository.save(payment);

        publishPaymentEvent(KafkaTopics.PAYMENT_REFUNDED, "PAYMENT_REFUNDED", saved,
                Map.of("refundAmount", refundAmount, "fullRefund", fullRefund));
        log.info("Payment refunded paymentId={}, amount={}", paymentId, refundAmount);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PaymentDtos.PaymentResponse getPaymentById(UUID paymentId) {
        return toResponse(findPayment(paymentId));
    }

    // Handles ORDER_CREATED event from Kafka - auto-initiates payment
    @Transactional
    public void handleOrderCreated(Map<String, Object> orderEvent) {
        String orderId   = (String) orderEvent.get("orderId");
        String userId    = (String) orderEvent.get("userId");
        String userEmail = (String) orderEvent.get("userEmail");

        Object amountObj = orderEvent.get("totalAmount");
        BigDecimal amount = amountObj instanceof BigDecimal
                ? (BigDecimal) amountObj
                : new BigDecimal(amountObj.toString());

        log.info("Auto-initiating payment for orderId={}", orderId);

        PaymentDtos.InitiatePaymentRequest req = new PaymentDtos.InitiatePaymentRequest();
        req.setOrderId(UUID.fromString(orderId));
        req.setUserId(UUID.fromString(userId));
        req.setUserEmail(userEmail);
        req.setAmount(amount);
        req.setCurrency((String) orderEvent.getOrDefault("currency", "USD"));
        req.setPaymentMethod("CREDIT_CARD"); // Default; real flow would let user choose

        initiatePayment(req);
    }

    // ─── Private ───────────────────────────────────────────────────

    private boolean simulateGatewayCall(Payment payment) {
        // In production: integrate with Razorpay, Stripe, PayU etc.
        // Simulate 90% success rate for demo
        return Math.random() > 0.1;
    }

    private Payment findPayment(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(
                        "Payment not found: " + paymentId, "PAYMENT_NOT_FOUND", HttpStatus.NOT_FOUND));
    }

    private void publishPaymentEvent(String topic, String eventType, Payment payment,
                                     Map<String, Object> extra) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId",          UUID.randomUUID().toString());
        event.put("eventType",        eventType);
        event.put("paymentId",        payment.getId().toString());
        event.put("orderId",          payment.getOrderId().toString());
        event.put("userId",           payment.getUserId().toString());
        event.put("userEmail",        payment.getUserEmail());
        event.put("amount",           payment.getAmount());
        event.put("currency",         payment.getCurrency());
        event.put("status",           payment.getStatus().name());
        event.put("transactionId",    payment.getTransactionId());
        event.put("occurredAt",       Instant.now().toString());
        event.put("sourceService",    "payment-service");
        event.putAll(extra);

        kafkaTemplate.send(topic, payment.getOrderId().toString(), event)
                .whenComplete((r, ex) -> {
                    if (ex != null) log.error("Failed to publish {} event", eventType, ex);
                    else log.debug("Published {} for paymentId={}", eventType, payment.getId());
                });
    }

    private PaymentDtos.PaymentResponse toResponse(Payment payment) {
        return PaymentDtos.PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .method(payment.getMethod())
                .status(payment.getStatus())
                .transactionId(payment.getTransactionId())
                .failureReason(payment.getFailureReason())
                .refundAmount(payment.getRefundAmount())
                .completedAt(payment.getCompletedAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}