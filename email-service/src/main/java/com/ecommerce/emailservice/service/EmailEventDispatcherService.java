package com.ecommerce.emailservice.service;

import com.ecommerce.emailservice.dto.EmailRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps incoming Kafka domain events to EmailRequest objects.
 * Centralizes all email composition logic in one place.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailEventDispatcherService {

    private final EmailSenderService emailSenderService;

    // ── USER EVENTS ─────────────────────────────────────────────

    public void handleUserRegistered(Map<String, Object> event) {
        String email     = (String) event.get("email");
        String firstName = (String) event.get("firstName");
        String userId    = (String) event.get("entityId");

        Map<String, Object> vars = new HashMap<>();
        vars.put("firstName", firstName);
        vars.put("verificationLink", "https://yourdomain.com/verify?userId=" + userId);
        vars.put("supportEmail", "support@ecommerce.com");

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Welcome! Please verify your email")
                .templateName("welcome")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("USER_REGISTERED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched welcome email to={}", email);
    }

    public void handlePasswordReset(Map<String, Object> event) {
        String email      = (String) event.get("email");
        String firstName  = (String) event.get("firstName");
        String resetToken = (String) event.get("resetToken");
        String expiresAt  = (String) event.get("tokenExpiresAt");

        Map<String, Object> vars = new HashMap<>();
        vars.put("firstName", firstName);
        vars.put("resetLink", "https://yourdomain.com/reset-password?token=" + resetToken);
        vars.put("expiresAt", expiresAt);

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Reset your password")
                .templateName("password-reset")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("USER_PASSWORD_RESET")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched password-reset email to={}", email);
    }

    // ── ORDER EVENTS ─────────────────────────────────────────────

    public void handleOrderCreated(Map<String, Object> event) {
        String email   = (String) event.get("userEmail");
        String orderId = (String) event.get("orderId");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("totalAmount", event.get("totalAmount"));
        vars.put("currency",    event.get("currency"));
        vars.put("items",       event.get("items"));
        vars.put("trackingLink","https://yourdomain.com/orders/" + orderId);

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Order Confirmed #" + shortenId(orderId))
                .templateName("order-created")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("ORDER_CREATED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched order-created email to={}, orderId={}", email, orderId);
    }

    public void handleOrderShipped(Map<String, Object> event) {
        String email   = (String) event.get("userEmail");
        String orderId = (String) event.get("orderId");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("trackingLink", "https://yourdomain.com/track/" + orderId);

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Your order has shipped! #" + shortenId(orderId))
                .templateName("order-shipped")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("ORDER_SHIPPED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched order-shipped email to={}, orderId={}", email, orderId);
    }

    public void handleOrderDelivered(Map<String, Object> event) {
        String email   = (String) event.get("userEmail");
        String orderId = (String) event.get("orderId");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("reviewLink", "https://yourdomain.com/review/" + orderId);

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Order Delivered! Leave a review #" + shortenId(orderId))
                .templateName("order-delivered")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("ORDER_DELIVERED")
                .build();

        emailSenderService.sendEmail(request);
    }

    public void handleOrderCancelled(Map<String, Object> event) {
        String email   = (String) event.get("userEmail");
        String orderId = (String) event.get("orderId");
        String reason  = (String) event.getOrDefault("reason", "No reason provided");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("reason",  reason);
        vars.put("supportLink", "https://yourdomain.com/support");

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Order Cancelled #" + shortenId(orderId))
                .templateName("order-cancelled")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("ORDER_CANCELLED")
                .build();

        emailSenderService.sendEmail(request);
    }

    // ── PAYMENT EVENTS ────────────────────────────────────────────

    public void handlePaymentCompleted(Map<String, Object> event) {
        String email         = (String) event.get("userEmail");
        String paymentId     = (String) event.get("paymentId");
        String orderId       = (String) event.get("orderId");
        String transactionId = (String) event.get("transactionId");

        Map<String, Object> vars = new HashMap<>();
        vars.put("paymentId",     paymentId);
        vars.put("orderId",       orderId);
        vars.put("transactionId", transactionId);
        vars.put("amount",        event.get("amount"));
        vars.put("currency",      event.get("currency"));

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Payment Successful - Transaction " + shortenId(transactionId))
                .templateName("payment-success")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("PAYMENT_COMPLETED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched payment-success email to={}", email);
    }

    public void handlePaymentFailed(Map<String, Object> event) {
        String email   = (String) event.get("userEmail");
        String orderId = (String) event.get("orderId");
        String reason  = (String) event.getOrDefault("reason", "Unknown error");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId", orderId);
        vars.put("reason",  reason);
        vars.put("retryLink", "https://yourdomain.com/orders/" + orderId + "/pay");

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Payment Failed - Action Required #" + shortenId(orderId))
                .templateName("payment-failed")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("PAYMENT_FAILED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched payment-failed email to={}", email);
    }

    public void handlePaymentRefunded(Map<String, Object> event) {
        String email        = (String) event.get("userEmail");
        String orderId      = (String) event.get("orderId");
        Object refundAmount = event.get("refundAmount");

        Map<String, Object> vars = new HashMap<>();
        vars.put("orderId",      orderId);
        vars.put("refundAmount", refundAmount);
        vars.put("currency",     event.get("currency"));

        EmailRequest request = EmailRequest.builder()
                .to(email)
                .subject("Refund Processed for Order #" + shortenId(orderId))
                .templateName("payment-refunded")
                .variables(vars)
                .isHtml(true)
                .correlationId((String) event.get("eventId"))
                .sourceEventType("PAYMENT_REFUNDED")
                .build();

        emailSenderService.sendEmail(request);
        log.info("Dispatched refund email to={}", email);
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String shortenId(String id) {
        if (id == null || id.length() <= 8) return id;
        return id.substring(0, 8).toUpperCase();
    }
}