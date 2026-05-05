package com.ecommerce.common.events;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Base event class for all domain events published to Kafka.
 * Every event carries a unique ID, type, timestamp, and correlation ID
 * for distributed tracing.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public abstract class BaseEvent implements Serializable {

    private String eventId;
    private String eventType;
    private String correlationId;
    private String sourceService;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant occurredAt;

    private Integer version;

    /**
     * Factory method to initialize common event fields.
     * Call from subclass constructors.
     */
    protected void initEvent(String type, String sourceService) {
        this.eventId       = UUID.randomUUID().toString();
        this.eventType     = type;
        this.correlationId = UUID.randomUUID().toString();
        this.sourceService = sourceService;
        this.occurredAt    = Instant.now();
        this.version       = 1;
    }
}