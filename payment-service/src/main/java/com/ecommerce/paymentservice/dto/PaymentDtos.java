package com.ecommerce.paymentservice.dto;

import com.ecommerce.paymentservice.entity.Payment;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class PaymentDtos {

    @Data
    public static class InitiatePaymentRequest {
        @NotNull private UUID orderId;
        @NotNull private UUID userId;
        @NotBlank @Email private String userEmail;
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        private String currency;
        @NotBlank private String paymentMethod;
    }

    @Data
    public static class RefundRequest {
        @NotNull @DecimalMin("0.01") private BigDecimal refundAmount;
        @NotBlank private String reason;
    }

    @Data @Builder
    public static class PaymentResponse {
        private UUID id;
        private UUID orderId;
        private UUID userId;
        private BigDecimal amount;
        private String currency;
        private Payment.PaymentMethod method;
        private Payment.PaymentStatus status;
        private String transactionId;
        private String failureReason;
        private BigDecimal refundAmount;
        @JsonFormat(shape = JsonFormat.Shape.STRING) private Instant completedAt;
        @JsonFormat(shape = JsonFormat.Shape.STRING) private Instant createdAt;
    }
}