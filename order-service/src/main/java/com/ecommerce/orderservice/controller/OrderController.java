package com.ecommerce.orderservice.controller;

import com.ecommerce.common.dto.ApiResponse;
import com.ecommerce.orderservice.dto.OrderDtos;
import com.ecommerce.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Order Management", description = "APIs for order lifecycle management")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Create a new order")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> createOrder(
            @RequestHeader("X-User-Id")    UUID userId,
            @RequestHeader("X-User-Email") String userEmail,
            @Valid @RequestBody OrderDtos.CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order created", orderService.createOrder(userId, userEmail, request)));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> getOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(orderId)));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get orders for a user")
    public ResponseEntity<ApiResponse<Page<OrderDtos.OrderResponse>>> getUserOrders(
            @PathVariable UUID userId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrdersByUser(userId, pageable)));
    }

    @PostMapping("/{orderId}/confirm")
    @Operation(summary = "Confirm an order")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> confirmOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success("Order confirmed", orderService.confirmOrder(orderId)));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel an order")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> cancelOrder(
            @PathVariable UUID orderId,
            @Valid @RequestBody OrderDtos.CancelOrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Order cancelled",
                orderService.cancelOrder(orderId, request.getReason())));
    }

    @PostMapping("/{orderId}/ship")
    @Operation(summary = "Mark order as shipped")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> shipOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success("Order shipped", orderService.shipOrder(orderId)));
    }

    @PostMapping("/{orderId}/deliver")
    @Operation(summary = "Mark order as delivered")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> deliverOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success("Order delivered", orderService.deliverOrder(orderId)));
    }
}