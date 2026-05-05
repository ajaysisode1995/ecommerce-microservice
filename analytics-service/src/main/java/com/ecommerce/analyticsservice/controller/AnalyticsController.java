package com.ecommerce.analyticsservice.controller;

import com.ecommerce.analyticsservice.dto.AnalyticsDtos;
import com.ecommerce.analyticsservice.service.AnalyticsService;
import com.ecommerce.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Real-time business analytics and KPI dashboard APIs")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard summary for the last N days (default 30)")
    public ResponseEntity<ApiResponse<AnalyticsDtos.DashboardSummaryResponse>> getDashboard(
            @RequestParam(defaultValue = "30") int days) {
        if (days < 1 || days > 365) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("days must be between 1 and 365", "INVALID_PARAM"));
        }
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getDashboardSummary(days)));
    }

    @GetMapping("/dashboard/today")
    @Operation(summary = "Get today's real-time metrics summary")
    public ResponseEntity<ApiResponse<AnalyticsDtos.DailySummaryResponse>> getTodaySummary() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getTodaySummary()));
    }
}