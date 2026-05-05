package com.ecommerce.analyticsservice.service;

import com.ecommerce.analyticsservice.dto.AnalyticsDtos;
import com.ecommerce.analyticsservice.entity.DailySummary;
import com.ecommerce.analyticsservice.entity.EventLog;
import com.ecommerce.analyticsservice.repository.DailySummaryRepository;
import com.ecommerce.analyticsservice.repository.EventLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final EventLogRepository eventLogRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final ObjectMapper objectMapper;

    /**
     * Ingests any domain event into the analytics event log.
     * Idempotent: duplicate eventIds are silently ignored.
     */
    @Transactional
    public void ingestEvent(Map<String, Object> event, String eventType, String sourceService) {
        String eventId = (String) event.get("eventId");

        // Idempotency: skip already-processed events (Kafka at-least-once delivery)
        if (eventId != null && eventLogRepository.existsByEventId(eventId)) {
            log.debug("Skipping duplicate event eventId={}", eventId);
            return;
        }

        EventLog log = buildEventLog(event, eventType, sourceService);
        eventLogRepository.save(log);

        // Update pre-aggregated daily summary
        updateDailySummary(event, eventType);

        this.log.debug("Ingested event eventId={}, type={}", eventId, eventType);
    }

    // ── Dashboard / Reporting ────────────────────────────────────

    @Transactional(readOnly = true)
    public AnalyticsDtos.DashboardSummaryResponse getDashboardSummary(int days) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate from  = today.minusDays(days - 1L);

        List<DailySummary> summaries = dailySummaryRepository
                .findBySummaryDateBetweenOrderBySummaryDateDesc(from, today);

        long   totalOrders    = summaries.stream().mapToLong(DailySummary::getTotalOrders).sum();
        long   newUsers       = summaries.stream().mapToLong(DailySummary::getNewUsers).sum();
        BigDecimal totalRev   = summaries.stream().map(DailySummary::getTotalRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netRev     = summaries.stream().map(DailySummary::getNetRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long   successPay     = summaries.stream().mapToLong(DailySummary::getSuccessfulPayments).sum();
        long   failedPay      = summaries.stream().mapToLong(DailySummary::getFailedPayments).sum();

        double conversionRate = (totalOrders == 0) ? 0.0
                : (successPay * 100.0 / totalOrders);
        double paymentFailRate = (successPay + failedPay == 0) ? 0.0
                : (failedPay * 100.0 / (successPay + failedPay));

        return AnalyticsDtos.DashboardSummaryResponse.builder()
                .periodDays(days)
                .from(from)
                .to(today)
                .totalOrders(totalOrders)
                .newUsers(newUsers)
                .totalRevenue(totalRev)
                .netRevenue(netRev)
                .successfulPayments(successPay)
                .failedPayments(failedPay)
                .paymentConversionRate(Math.round(conversionRate * 100.0) / 100.0)
                .paymentFailureRate(Math.round(paymentFailRate * 100.0) / 100.0)
                .dailyBreakdown(summaries.stream().map(this::toDailySummaryDto).toList())
                .build();
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.DailySummaryResponse getTodaySummary() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailySummary summary = dailySummaryRepository.findBySummaryDate(today)
                .orElse(emptyDailySummary(today));
        return toDailySummaryDto(summary);
    }

    // ── Private Helpers ──────────────────────────────────────────

    @Transactional
    public void updateDailySummary(Map<String, Object> event, String eventType) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        DailySummary summary = dailySummaryRepository.findBySummaryDate(today)
                .orElseGet(() -> DailySummary.builder().summaryDate(today).build());

        switch (eventType) {
            case "ORDER_CREATED"    -> summary.setTotalOrders(summary.getTotalOrders() + 1);
            case "ORDER_CONFIRMED"  -> summary.setConfirmedOrders(summary.getConfirmedOrders() + 1);
            case "ORDER_CANCELLED"  -> summary.setCancelledOrders(summary.getCancelledOrders() + 1);
            case "ORDER_DELIVERED"  -> summary.setDeliveredOrders(summary.getDeliveredOrders() + 1);
            case "PAYMENT_COMPLETED" -> {
                summary.setSuccessfulPayments(summary.getSuccessfulPayments() + 1);
                BigDecimal amount = parseAmount(event.get("amount"));
                summary.setTotalRevenue(summary.getTotalRevenue().add(amount));
                summary.setNetRevenue(summary.getTotalRevenue().subtract(summary.getTotalRefunds()));
            }
            case "PAYMENT_FAILED"   -> summary.setFailedPayments(summary.getFailedPayments() + 1);
            case "PAYMENT_REFUNDED" -> {
                BigDecimal refund = parseAmount(event.get("refundAmount"));
                summary.setTotalRefunds(summary.getTotalRefunds().add(refund));
                summary.setNetRevenue(summary.getTotalRevenue().subtract(summary.getTotalRefunds()));
            }
            case "USER_REGISTERED"  -> summary.setNewUsers(summary.getNewUsers() + 1);
            default -> { /* no summary update needed */ }
        }

        dailySummaryRepository.save(summary);
    }

    private EventLog buildEventLog(Map<String, Object> event, String eventType, String sourceService) {
        String rawPayload = "";
        try {
            rawPayload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.warn("Could not serialize event to JSON: {}", e.getMessage());
        }

        return EventLog.builder()
                .eventId((String) event.get("eventId"))
                .eventType(eventType)
                .sourceService(sourceService)
                .userId((String) event.get("userId"))
                .orderId((String) event.get("orderId"))
                .paymentId((String) event.get("paymentId"))
                .amount(parseAmount(event.get("amount")))
                .currency((String) event.get("currency"))
                .status((String) event.get("status"))
                .rawPayload(rawPayload)
                .occurredAt(parseInstant(event.get("occurredAt")))
                .build();
    }

    private BigDecimal parseAmount(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        try { return new BigDecimal(value.toString()); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }

    private Instant parseInstant(Object value) {
        if (value == null) return Instant.now();
        try { return Instant.parse(value.toString()); }
        catch (Exception e) { return Instant.now(); }
    }

    private DailySummary emptyDailySummary(LocalDate date) {
        return DailySummary.builder().summaryDate(date).build();
    }

    private AnalyticsDtos.DailySummaryResponse toDailySummaryDto(DailySummary s) {
        return AnalyticsDtos.DailySummaryResponse.builder()
                .date(s.getSummaryDate())
                .totalOrders(s.getTotalOrders())
                .confirmedOrders(s.getConfirmedOrders())
                .cancelledOrders(s.getCancelledOrders())
                .deliveredOrders(s.getDeliveredOrders())
                .totalRevenue(s.getTotalRevenue())
                .totalRefunds(s.getTotalRefunds())
                .netRevenue(s.getNetRevenue())
                .newUsers(s.getNewUsers())
                .successfulPayments(s.getSuccessfulPayments())
                .failedPayments(s.getFailedPayments())
                .lastUpdated(s.getLastUpdated())
                .build();
    }
}