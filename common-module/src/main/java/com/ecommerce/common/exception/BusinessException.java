package com.ecommerce.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;


/**
 * Base exception for all business exceptions across microservices.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public BusinessException(String message, String errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode  = errorCode;
        this.httpStatus = httpStatus;
    }

    public BusinessException(String message, String errorCode) {
        this(message, errorCode, HttpStatus.BAD_REQUEST);
    }
}

// ─────────────────────────────────────────────────────────────────

class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String resource, String id) {
        super(resource + " not found with id: " + id,
                "RESOURCE_NOT_FOUND",
                HttpStatus.NOT_FOUND);
    }
}

class DuplicateResourceException extends BusinessException {
    public DuplicateResourceException(String resource, String field, String value) {
        super(resource + " already exists with " + field + ": " + value,
                "DUPLICATE_RESOURCE",
                HttpStatus.CONFLICT);
    }
}

class KafkaPublishException extends BusinessException {
    public KafkaPublishException(String topic, String reason) {
        super("Failed to publish event to topic: " + topic + ". Reason: " + reason,
                "KAFKA_PUBLISH_FAILED",
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

class ValidationException extends BusinessException {
    public ValidationException(String message) {
        super(message, "VALIDATION_ERROR", HttpStatus.BAD_REQUEST);
    }
}