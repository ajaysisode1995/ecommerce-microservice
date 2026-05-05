package com.ecommerce.analyticsservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

/**
 * Pre-aggregated daily metrics for fast dashboard queries.
 * Updated incrementally as events arrive — avoids expensive
 * full-table scans on the event_log for common KPIs.
 */
@Entity
@Table(name = "daily_summary",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_daily_summary_date", columnNames = "summary_date"),
        indexes = @Index(name = "idx_daily_summary_date", columnList = "summary_date DESC"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class DailySummary {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "summary_date", nullable = false, unique = true)
    private LocalDate summaryDate;

    @Column(name = "total_orders")
    @Builder.Default
    private long totalOrders = 0L;

    @Column(name = "confirmed_orders")
    @Builder.Default
    private long confirmedOrders = 0L;

    @Column(name = "cancelled_orders")
    @Builder.Default
    private long cancelledOrders = 0L;

    @Column(name = "delivered_orders")
    @Builder.Default
    private long deliveredOrders = 0L;

    @Column(name = "total_revenue", precision = 16, scale = 2)
    @Builder.Default
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @Column(name = "total_refunds", precision = 16, scale = 2)
    @Builder.Default
    private BigDecimal totalRefunds = BigDecimal.ZERO;

    @Column(name = "net_revenue", precision = 16, scale = 2)
    @Builder.Default
    private BigDecimal netRevenue = BigDecimal.ZERO;

    @Column(name = "new_users")
    @Builder.Default
    private long newUsers = 0L;

    @Column(name = "successful_payments")
    @Builder.Default
    private long successfulPayments = 0L;

    @Column(name = "failed_payments")
    @Builder.Default
    private long failedPayments = 0L;

    @UpdateTimestamp
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;

    @Version
    @Builder.Default
    private Long version = 0L;
}