package com.ecommerce.analyticsservice.repository;

import com.ecommerce.analyticsservice.entity.DailySummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DailySummaryRepository extends JpaRepository<DailySummary, UUID> {

    Optional<DailySummary> findBySummaryDate(LocalDate date);

    List<DailySummary> findBySummaryDateBetweenOrderBySummaryDateDesc(LocalDate from, LocalDate to);

    @Query("SELECT d FROM DailySummary d ORDER BY d.summaryDate DESC")
    List<DailySummary> findRecentSummaries(Pageable pageable);
}
