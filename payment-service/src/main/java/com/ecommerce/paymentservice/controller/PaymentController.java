package com.ecommerce.paymentservice.controller;

import com.ecommerce.common.dto.ApiResponse;
import com.ecommerce.paymentservice.dto.PaymentDtos;
import com.ecommerce.paymentservice.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Management", description = "APIs for payment processing and refunds")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Initiate a payment")
    public ResponseEntity<ApiResponse<PaymentDtos.PaymentResponse>> initiatePayment(
            @Valid @RequestBody PaymentDtos.InitiatePaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment initiated", paymentService.initiatePayment(request)));
    }

    @PostMapping("/{paymentId}/process")
    @Operation(summary = "Process/capture a payment")
    public ResponseEntity<ApiResponse<PaymentDtos.PaymentResponse>> processPayment(
            @PathVariable UUID paymentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.processPayment(paymentId)));
    }

    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Refund a payment")
    public ResponseEntity<ApiResponse<PaymentDtos.PaymentResponse>> refundPayment(
            @PathVariable UUID paymentId,
            @Valid @RequestBody PaymentDtos.RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Refund initiated",
                paymentService.refundPayment(paymentId, request.getRefundAmount())));
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentDtos.PaymentResponse>> getPayment(
            @PathVariable UUID paymentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentById(paymentId)));
    }
}