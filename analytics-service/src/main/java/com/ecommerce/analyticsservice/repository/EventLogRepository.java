package com.ecommerce.analyticsservice.repository;

import com.ecommerce.analyticsservice.entity.DailySummary;
import com.ecommerce.analyticsservice.entity.EventLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EventLogRepository extends JpaRepository<EventLog, UUID> {

    boolean existsByEventId(String eventId);  // idempotency check

    Page<EventLog> findByEventTypeOrderByOccurredAtDesc(String eventType, Pageable pageable);

    Page<EventLog> findByUserIdOrderByOccurredAtDesc(String userId, Pageable pageable);

    @Query("SELECT e FROM EventLog e WHERE e.occurredAt BETWEEN :from AND :to ORDER BY e.occurredAt DESC")
    List<EventLog> findByDateRange(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(e) FROM EventLog e WHERE e.eventType = :eventType AND e.occurredAt BETWEEN :from AND :to")
    long countByEventTypeAndDateRange(@Param("eventType") String eventType,
                                      @Param("from") Instant from,
                                      @Param("to") Instant to);
}

