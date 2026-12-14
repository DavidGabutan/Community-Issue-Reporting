package edu.cit.gabutan.notification.controller;

import edu.cit.gabutan.notification.dto.NotificationResponse;
import edu.cit.gabutan.notification.dto.NotificationUnreadCountResponse;
import edu.cit.gabutan.notification.dto.NotificationReadUpdateResponse;
import edu.cit.gabutan.notification.service.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            Principal principal) {

        return ResponseEntity.ok(
                notificationService.getMyNotifications(
                        principal.getName())
        );
    }

    @GetMapping("/unread-count")
    public ResponseEntity<NotificationUnreadCountResponse> getUnreadCount(
            Principal principal) {

        return ResponseEntity.ok(
                new NotificationUnreadCountResponse(
                        notificationService.getUnreadCount(
                                principal.getName())
                )
        );
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long notificationId,
            Principal principal) {

        notificationService.markAsRead(
                principal.getName(),
                notificationId
        );

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<NotificationReadUpdateResponse> markAllAsRead(
            Principal principal) {

        int updatedCount =
                notificationService.markAllAsRead(principal.getName());

        return ResponseEntity.ok(
                new NotificationReadUpdateResponse(
                        updatedCount,
                        "Notifications marked as read."
                )
        );
    }
}