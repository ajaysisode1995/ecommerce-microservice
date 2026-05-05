package com.ecommerce.common.util;

/**
 * Centralized Kafka topic definitions for all microservices.
 * Using constants prevents typos and ensures topic name consistency.
 */
public final class KafkaTopics {

    private KafkaTopics() {}

    // ===================== USER EVENTS =====================
    public static final String USER_REGISTERED        = "user.registered";
    public static final String USER_UPDATED           = "user.updated";
    public static final String USER_DELETED           = "user.deleted";
    public static final String USER_PASSWORD_RESET    = "user.password.reset";
    public static final String USER_EMAIL_VERIFIED    = "user.email.verified";

    // ===================== ORDER EVENTS =====================
    public static final String ORDER_CREATED          = "order.created";
    public static final String ORDER_CONFIRMED        = "order.confirmed";
    public static final String ORDER_CANCELLED        = "order.cancelled";
    public static final String ORDER_SHIPPED          = "order.shipped";
    public static final String ORDER_DELIVERED        = "order.delivered";
    public static final String ORDER_REFUND_REQUESTED = "order.refund.requested";

    // ===================== PAYMENT EVENTS =====================
    public static final String PAYMENT_INITIATED      = "payment.initiated";
    public static final String PAYMENT_COMPLETED      = "payment.completed";
    public static final String PAYMENT_FAILED         = "payment.failed";
    public static final String PAYMENT_REFUNDED       = "payment.refunded";

    // ===================== NOTIFICATION EVENTS =====================
    public static final String NOTIFICATION_SEND      = "notification.send";
    public static final String NOTIFICATION_SENT      = "notification.sent";
    public static final String NOTIFICATION_FAILED    = "notification.failed";

    // ===================== EMAIL EVENTS =====================
    public static final String EMAIL_SEND             = "email.send";
    public static final String EMAIL_SENT             = "email.sent";
    public static final String EMAIL_FAILED           = "email.failed";

    // ===================== ANALYTICS EVENTS =====================
    public static final String ANALYTICS_USER_ACTION  = "analytics.user.action";
    public static final String ANALYTICS_ORDER_EVENT  = "analytics.order.event";
    public static final String ANALYTICS_PAYMENT_EVENT= "analytics.payment.event";

    // ===================== DEAD LETTER TOPICS =====================
    public static final String DLT_SUFFIX             = ".DLT";
    public static final String USER_REGISTERED_DLT    = USER_REGISTERED + DLT_SUFFIX;
    public static final String ORDER_CREATED_DLT      = ORDER_CREATED + DLT_SUFFIX;
    public static final String PAYMENT_INITIATED_DLT  = PAYMENT_INITIATED + DLT_SUFFIX;
    public static final String EMAIL_SEND_DLT         = EMAIL_SEND + DLT_SUFFIX;
}