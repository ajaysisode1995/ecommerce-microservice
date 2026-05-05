package com.ecommerce.orderservice.dto;

import com.ecommerce.orderservice.entity.Order;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class OrderDtos {

    @Data
    public static class CreateOrderRequest {
        @NotEmpty(message = "Order must have at least one item")
        @Valid
        private List<OrderItemRequest> items;

        @NotBlank(message = "Shipping address is required")
        private String shippingAddress;

        private String currency;
    }

    @Data
    public static class OrderItemRequest {
        @NotBlank private String productId;
        @NotBlank private String productName;
        @Min(1) private int quantity;
        @NotNull @DecimalMin("0.01") private BigDecimal unitPrice;
    }

    @Data
    public static class CancelOrderRequest {
        @NotBlank private String reason;
    }

    @Data @Builder
    public static class OrderResponse {
        private UUID id;
        private UUID userId;
        private Order.OrderStatus status;
        private BigDecimal totalAmount;
        private String currency;
        private String shippingAddress;
        private String paymentId;
        private List<OrderItemResponse> items;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant createdAt;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant updatedAt;
    }

    @Data @Builder
    public static class OrderItemResponse {
        private String productId;
        private String productName;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
    }
}