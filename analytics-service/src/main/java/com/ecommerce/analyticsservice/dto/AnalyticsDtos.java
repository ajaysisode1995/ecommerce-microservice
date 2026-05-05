package com.ecommerce.analyticsservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class AnalyticsDtos {

    @Data @Builder
    public static class DashboardSummaryResponse {
        private int periodDays;
        private LocalDate from;
        private LocalDate to;

        // Totals across period
        private long totalOrders;
        private long newUsers;
        private BigDecimal totalRevenue;
        private BigDecimal netRevenue;
        private long successfulPayments;
        private long failedPayments;
        private double paymentConversionRate;   // %
        private double paymentFailureRate;      // %

        // Per-day breakdown
        private List<DailySummaryResponse> dailyBreakdown;
    }

    @Data @Builder
    public static class DailySummaryResponse {
        private LocalDate date;
        private long totalOrders;
        private long confirmedOrders;
        private long cancelledOrders;
        private long deliveredOrders;
        private BigDecimal totalRevenue;
        private BigDecimal totalRefunds;
        private BigDecimal netRevenue;
        private long newUsers;
        private long successfulPayments;
        private long failedPayments;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant lastUpdated;
    }

    @Data @Builder
    public static class EventLogResponse {
        private String eventId;
        private String eventType;
        private String sourceService;
        private String userId;
        private String orderId;
        private BigDecimal amount;
        private String currency;
        private String status;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant occurredAt;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant ingestedAt;
    }
}