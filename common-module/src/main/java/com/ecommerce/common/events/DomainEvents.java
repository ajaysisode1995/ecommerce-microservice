package com.ecommerce.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────
// USER EVENTS
// ─────────────────────────────────────────────────────────────────

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class UserRegisteredEvent extends BaseEvent {
    private String userId;
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;

    public static UserRegisteredEvent of(String userId, String email,
                                         String firstName, String lastName,
                                         String phoneNumber) {
        var event = new UserRegisteredEvent(userId, email, firstName, lastName, phoneNumber);
        event.initEvent("USER_REGISTERED", "user-service");
        return event;
    }
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class UserUpdatedEvent extends BaseEvent {
    private String userId;
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;

    public static UserUpdatedEvent of(String userId, String email,
                                      String firstName, String lastName,
                                      String phoneNumber) {
        var event = new UserUpdatedEvent(userId, email, firstName, lastName, phoneNumber);
        event.initEvent("USER_UPDATED", "user-service");
        return event;
    }
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class UserPasswordResetEvent extends BaseEvent {
    private String userId;
    private String email;
    private String resetToken;
    private Instant tokenExpiresAt;

    public static UserPasswordResetEvent of(String userId, String email,
                                            String resetToken, Instant expiresAt) {
        var event = new UserPasswordResetEvent(userId, email, resetToken, expiresAt);
        event.initEvent("USER_PASSWORD_RESET", "user-service");
        return event;
    }
}

// ─────────────────────────────────────────────────────────────────
// ORDER EVENTS
// ─────────────────────────────────────────────────────────────────

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class OrderCreatedEvent extends BaseEvent {
    private String orderId;
    private String userId;
    private String userEmail;
    private List<OrderItemDto> items;
    private BigDecimal totalAmount;
    private String currency;
    private String shippingAddress;

    public static OrderCreatedEvent of(String orderId, String userId,
                                       String userEmail, List<OrderItemDto> items,
                                       BigDecimal totalAmount, String currency,
                                       String shippingAddress) {
        var event = new OrderCreatedEvent(orderId, userId, userEmail, items,
                totalAmount, currency, shippingAddress);
        event.initEvent("ORDER_CREATED", "order-service");
        return event;
    }

    public record OrderItemDto(String productId, String productName,
                               int quantity, BigDecimal unitPrice) {}
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class OrderStatusChangedEvent extends BaseEvent {
    private String orderId;
    private String userId;
    private String userEmail;
    private String previousStatus;
    private String newStatus;
    private String reason;

    public static OrderStatusChangedEvent of(String orderId, String userId,
                                             String userEmail, String previousStatus,
                                             String newStatus, String reason,
                                             String eventType) {
        var event = new OrderStatusChangedEvent(orderId, userId, userEmail,
                previousStatus, newStatus, reason);
        event.initEvent(eventType, "order-service");
        return event;
    }
}

// ─────────────────────────────────────────────────────────────────
// PAYMENT EVENTS
// ─────────────────────────────────────────────────────────────────

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class PaymentInitiatedEvent extends BaseEvent {
    private String paymentId;
    private String orderId;
    private String userId;
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;

    public static PaymentInitiatedEvent of(String paymentId, String orderId,
                                           String userId, BigDecimal amount,
                                           String currency, String paymentMethod) {
        var event = new PaymentInitiatedEvent(paymentId, orderId, userId,
                amount, currency, paymentMethod);
        event.initEvent("PAYMENT_INITIATED", "payment-service");
        return event;
    }
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class PaymentCompletedEvent extends BaseEvent {
    private String paymentId;
    private String orderId;
    private String userId;
    private String userEmail;
    private BigDecimal amount;
    private String currency;
    private String transactionId;
    private Instant completedAt;

    public static PaymentCompletedEvent of(String paymentId, String orderId,
                                           String userId, String userEmail,
                                           BigDecimal amount, String currency,
                                           String transactionId) {
        var event = new PaymentCompletedEvent(paymentId, orderId, userId, userEmail,
                amount, currency, transactionId, Instant.now());
        event.initEvent("PAYMENT_COMPLETED", "payment-service");
        return event;
    }
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class PaymentFailedEvent extends BaseEvent {
    private String paymentId;
    private String orderId;
    private String userId;
    private String userEmail;
    private BigDecimal amount;
    private String failureReason;
    private String errorCode;

    public static PaymentFailedEvent of(String paymentId, String orderId,
                                        String userId, String userEmail,
                                        BigDecimal amount, String failureReason,
                                        String errorCode) {
        var event = new PaymentFailedEvent(paymentId, orderId, userId, userEmail,
                amount, failureReason, errorCode);
        event.initEvent("PAYMENT_FAILED", "payment-service");
        return event;
    }
}

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class PaymentRefundedEvent extends BaseEvent {
    private String paymentId;
    private String orderId;
    private String userId;
    private String userEmail;
    private BigDecimal refundAmount;
    private String refundTransactionId;

    public static PaymentRefundedEvent of(String paymentId, String orderId,
                                          String userId, String userEmail,
                                          BigDecimal refundAmount,
                                          String refundTransactionId) {
        var event = new PaymentRefundedEvent(paymentId, orderId, userId, userEmail,
                refundAmount, refundTransactionId);
        event.initEvent("PAYMENT_REFUNDED", "payment-service");
        return event;
    }
}

// ─────────────────────────────────────────────────────────────────
// NOTIFICATION EVENTS
// ─────────────────────────────────────────────────────────────────

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class NotificationSendEvent extends BaseEvent {
    private String recipientUserId;
    private String channel;          // EMAIL, SMS, PUSH
    private String templateId;
    private String subject;
    private String body;
    private java.util.Map<String, String> templateVariables;
    private String priority;         // HIGH, NORMAL, LOW

    public static NotificationSendEvent of(String recipientUserId, String channel,
                                           String templateId, String subject,
                                           String body,
                                           java.util.Map<String, String> vars,
                                           String priority) {
        var event = new NotificationSendEvent(recipientUserId, channel, templateId,
                subject, body, vars, priority);
        event.initEvent("NOTIFICATION_SEND", "notification-service");
        return event;
    }
}

// ─────────────────────────────────────────────────────────────────
// EMAIL EVENTS
// ─────────────────────────────────────────────────────────────────

@Data @SuperBuilder @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
class EmailSendEvent extends BaseEvent {
    private String to;
    private String cc;
    private String subject;
    private String templateName;
    private java.util.Map<String, Object> variables;
    private boolean isHtml;

    public static EmailSendEvent of(String to, String subject, String templateName,
                                    java.util.Map<String, Object> variables) {
        var event = new EmailSendEvent(to, null, subject, templateName, variables, true);
        event.initEvent("EMAIL_SEND", "email-service");
        return event;
    }
}