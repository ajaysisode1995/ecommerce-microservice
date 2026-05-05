package com.ecommerce.emailservice.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * Internal DTO representing a request to send an email.
 * Built from incoming Kafka event payloads.
 */
@Data
@Builder
public class EmailRequest {
    private String to;
    private String cc;
    private String bcc;
    private String subject;
    private String templateName;           // maps to /templates/email/<templateName>.html
    private Map<String, Object> variables; // Thymeleaf template variables
    private boolean isHtml;
    private String plainTextBody;          // fallback if template rendering fails
    private String correlationId;          // for distributed tracing
    private String sourceEventType;        // which Kafka event triggered this
}