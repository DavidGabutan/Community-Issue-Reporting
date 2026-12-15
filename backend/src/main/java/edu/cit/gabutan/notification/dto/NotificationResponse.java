package edu.cit.gabutan.notification.dto;

import edu.cit.gabutan.notification.entity.NotificationChannel;
import edu.cit.gabutan.notification.entity.NotificationDeliveryStatus;
import edu.cit.gabutan.notification.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long reportId,
        String referenceNumber,
        String reportTitle,
        NotificationType type,
        NotificationChannel channel,
        NotificationDeliveryStatus deliveryStatus,
        String message,
        LocalDateTime createdAt,
        LocalDateTime deliveredAt,
        boolean isRead,
        LocalDateTime readAt
) {}