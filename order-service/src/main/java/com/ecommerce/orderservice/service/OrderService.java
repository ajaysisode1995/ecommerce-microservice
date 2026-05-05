package com.ecommerce.orderservice.service;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.util.KafkaTopics;
import com.ecommerce.orderservice.dto.OrderDtos;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public OrderDtos.OrderResponse createOrder(UUID userId, String userEmail,
                                               OrderDtos.CreateOrderRequest request) {
        log.info("Creating order for userId={}", userId);

        // Calculate total
        BigDecimal total = request.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .userId(userId)
                .userEmail(userEmail)
                .totalAmount(total)
                .currency(request.getCurrency() != null ? request.getCurrency() : "USD")
                .shippingAddress(request.getShippingAddress())
                .status(Order.OrderStatus.PENDING)
                .build();

        // Build items
        request.getItems().forEach(itemReq -> {
            var item = com.ecommerce.orderservice.entity.OrderItem.builder()
                    .productId(itemReq.getProductId())
                    .productName(itemReq.getProductName())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .build();
            order.addItem(item);
        });

        Order savedOrder = orderRepository.save(order);

        // Publish ORDER_CREATED event
        publishOrderEvent(KafkaTopics.ORDER_CREATED, "ORDER_CREATED", savedOrder,
                Map.of("requiresPayment", true));

        log.info("Order created successfully orderId={}", savedOrder.getId());
        return toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderResponse getOrderById(UUID orderId) {
        return toResponse(findOrder(orderId));
    }

    @Transactional(readOnly = true)
    public Page<OrderDtos.OrderResponse> getOrdersByUser(UUID userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    @Transactional
    public OrderDtos.OrderResponse confirmOrder(UUID orderId) {
        Order order = findOrder(orderId);

        if (order.getStatus() != Order.OrderStatus.PENDING) {
            throw new BusinessException("Order cannot be confirmed in status: " + order.getStatus(),
                    "ORDER_INVALID_STATE", HttpStatus.BAD_REQUEST);
        }

        order.setStatus(Order.OrderStatus.CONFIRMED);
        Order saved = orderRepository.save(order);

        publishOrderEvent(KafkaTopics.ORDER_CONFIRMED, "ORDER_CONFIRMED", saved, Map.of());
        log.info("Order confirmed orderId={}", orderId);
        return toResponse(saved);
    }

    @Transactional
    public OrderDtos.OrderResponse cancelOrder(UUID orderId, String reason) {
        Order order = findOrder(orderId);

        if (!order.isCancellable()) {
            throw new BusinessException("Order cannot be cancelled in status: " + order.getStatus(),
                    "ORDER_NOT_CANCELLABLE", HttpStatus.BAD_REQUEST);
        }

        Order.OrderStatus previousStatus = order.getStatus();
        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setCancellationReason(reason);
        Order saved = orderRepository.save(order);

        publishOrderEvent(KafkaTopics.ORDER_CANCELLED, "ORDER_CANCELLED", saved,
                Map.of("previousStatus", previousStatus.name(), "reason", reason));
        log.info("Order cancelled orderId={}, reason={}", orderId, reason);
        return toResponse(saved);
    }

    @Transactional
    public void handlePaymentCompleted(String orderId, String paymentId) {
        orderRepository.findById(UUID.fromString(orderId)).ifPresent(order -> {
            order.setStatus(Order.OrderStatus.PROCESSING);
            order.setPaymentId(paymentId);
            Order saved = orderRepository.save(order);
            publishOrderEvent(KafkaTopics.ORDER_CONFIRMED, "ORDER_PAYMENT_CONFIRMED", saved, Map.of());
            log.info("Order moved to PROCESSING after payment orderId={}", orderId);
        });
    }

    @Transactional
    public void handlePaymentFailed(String orderId) {
        orderRepository.findById(UUID.fromString(orderId)).ifPresent(order -> {
            order.setStatus(Order.OrderStatus.PAYMENT_FAILED);
            orderRepository.save(order);
            log.warn("Order payment failed orderId={}", orderId);
        });
    }

    @Transactional
    public OrderDtos.OrderResponse shipOrder(UUID orderId) {
        Order order = findOrder(orderId);
        order.setStatus(Order.OrderStatus.SHIPPED);
        Order saved = orderRepository.save(order);
        publishOrderEvent(KafkaTopics.ORDER_SHIPPED, "ORDER_SHIPPED", saved, Map.of());
        return toResponse(saved);
    }

    @Transactional
    public OrderDtos.OrderResponse deliverOrder(UUID orderId) {
        Order order = findOrder(orderId);
        order.setStatus(Order.OrderStatus.DELIVERED);
        Order saved = orderRepository.save(order);
        publishOrderEvent(KafkaTopics.ORDER_DELIVERED, "ORDER_DELIVERED", saved, Map.of());
        return toResponse(saved);
    }

    // ─── Helpers ───────────────────────────────────────────────────

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(
                        "Order not found: " + orderId, "ORDER_NOT_FOUND", HttpStatus.NOT_FOUND));
    }

    private void publishOrderEvent(String topic, String eventType, Order order,
                                   Map<String, Object> extra) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId",      UUID.randomUUID().toString());
        event.put("eventType",    eventType);
        event.put("orderId",      order.getId().toString());
        event.put("userId",       order.getUserId().toString());
        event.put("userEmail",    order.getUserEmail());
        event.put("status",       order.getStatus().name());
        event.put("totalAmount",  order.getTotalAmount());
        event.put("currency",     order.getCurrency());
        event.put("occurredAt",   Instant.now().toString());
        event.put("sourceService","order-service");
        event.putAll(extra);

        // Items snapshot
        List<Map<String, Object>> items = order.getItems().stream().map(item -> {
            Map<String, Object> i = new HashMap<>();
            i.put("productId",   item.getProductId());
            i.put("productName", item.getProductName());
            i.put("quantity",    item.getQuantity());
            i.put("unitPrice",   item.getUnitPrice());
            return i;
        }).collect(Collectors.toList());
        event.put("items", items);

        kafkaTemplate.send(topic, order.getId().toString(), event)
                .whenComplete((r, ex) -> {
                    if (ex != null) log.error("Failed to publish {} to {}", eventType, topic, ex);
                    else log.debug("Published {} event for orderId={}", eventType, order.getId());
                });
    }

    private OrderDtos.OrderResponse toResponse(Order order) {
        return OrderDtos.OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .currency(order.getCurrency())
                .shippingAddress(order.getShippingAddress())
                .paymentId(order.getPaymentId())
                .items(order.getItems().stream()
                        .map(i -> OrderDtos.OrderItemResponse.builder()
                                .productId(i.getProductId())
                                .productName(i.getProductName())
                                .quantity(i.getQuantity())
                                .unitPrice(i.getUnitPrice())
                                .totalPrice(i.getTotalPrice())
                                .build())
                        .collect(Collectors.toList()))
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}