package com.ecommerce.notificationservice.dto;

import com.ecommerce.notificationservice.entity.Notification;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

public class NotificationDtos {

    @Data @Builder
    public static class NotificationResponse {
        private UUID id;
        private String userId;
        private Notification.Channel channel;
        private Notification.NotificationStatus status;
        private String subject;
        private String body;
        private Notification.Priority priority;
        private String sourceEventType;
        private boolean isRead;

        @JsonFormat(shape = JsonFormat.Shape.STRING) private Instant createdAt;
        @JsonFormat(shape = JsonFormat.Shape.STRING) private Instant sentAt;
        @JsonFormat(shape = JsonFormat.Shape.STRING) private Instant readAt;
    }

    @Data @Builder
    public static class UnreadCountResponse {
        private String userId;
        private long unreadCount;
    }

    @Data @Builder
    public static class NotificationPageResponse {
        private java.util.List<NotificationResponse> notifications;
        private long totalElements;
        private int totalPages;
        private int currentPage;
        private long unreadCount;
    }
}