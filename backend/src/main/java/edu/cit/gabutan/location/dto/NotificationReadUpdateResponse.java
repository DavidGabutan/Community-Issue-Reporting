package edu.cit.gabutan.notification.dto;

public record NotificationReadUpdateResponse(
        int updatedCount,
        String message
) {}