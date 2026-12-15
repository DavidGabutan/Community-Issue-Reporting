package edu.cit.gabutan.notification.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.notification.dto.NotificationResponse;
import edu.cit.gabutan.notification.entity.Notification;
import edu.cit.gabutan.notification.entity.NotificationChannel;
import edu.cit.gabutan.notification.entity.NotificationDeliveryStatus;
import edu.cit.gabutan.notification.entity.NotificationType;
import edu.cit.gabutan.notification.repository.NotificationRepository;
import edu.cit.gabutan.report.entity.IssueReport;
import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Notification createInAppNotification(
            User recipient,
            IssueReport report,
            NotificationType type,
            String message) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setReport(report);
        notification.setType(type);
        notification.setChannel(NotificationChannel.IN_APP);
        notification.setDeliveryStatus(NotificationDeliveryStatus.SENT);
        notification.setMessage(message);
        notification.setDeliveredAt(LocalDateTime.now());

        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification createPendingEmailNotification(
            User recipient,
            IssueReport report,
            NotificationType type,
            String message) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setReport(report);
        notification.setType(type);
        notification.setChannel(NotificationChannel.EMAIL);
        notification.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
        notification.setMessage(message);

        return notificationRepository.save(notification);
    }

    @Transactional
    public void markEmailSent(Long notificationId) {

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Notification not found."));

        notification.setDeliveryStatus(NotificationDeliveryStatus.SENT);
        notification.setDeliveredAt(LocalDateTime.now());
        notification.setFailureReason(null);

        notificationRepository.save(notification);
    }

    @Transactional
    public void markEmailFailed(Long notificationId, String reason) {

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Notification not found."));

        notification.setDeliveryStatus(NotificationDeliveryStatus.FAILED);
        notification.setFailureReason(reason);

        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String email) {

        User recipient = findRecipient(email);

        return notificationRepository
                .findByRecipient_IdAndChannelOrderByCreatedAtDesc(
                        recipient.getId(),
                        NotificationChannel.IN_APP
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String email) {

        User recipient = findRecipient(email);

        return notificationRepository
                .countByRecipient_IdAndChannelAndReadFalse(
                        recipient.getId(),
                        NotificationChannel.IN_APP
                );
    }

    @Transactional
    public void markAsRead(String email, Long notificationId) {

        User recipient = findRecipient(email);

        Notification notification = notificationRepository
                .findByIdAndRecipient_IdAndChannel(
                        notificationId,
                        recipient.getId(),
                        NotificationChannel.IN_APP
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found."
                ));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());

            notificationRepository.save(notification);
        }
    }

    @Transactional
    public int markAllAsRead(String email) {

        User recipient = findRecipient(email);

        List<Notification> notifications =
                notificationRepository
                        .findByRecipient_IdAndChannelOrderByCreatedAtDesc(
                                recipient.getId(),
                                NotificationChannel.IN_APP
                        );

        LocalDateTime now = LocalDateTime.now();
        int updatedCount = 0;

        for (Notification notification : notifications) {
            if (!notification.isRead()) {
                notification.setRead(true);
                notification.setReadAt(now);
                updatedCount++;
            }
        }

        notificationRepository.saveAll(notifications);

        return updatedCount;
    }

    private User findRecipient(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));
    }

    private NotificationResponse toResponse(Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getReport().getId(),
                notification.getReport().getReferenceNumber(),
                notification.getReport().getTitle(),
                notification.getType(),
                notification.getChannel(),
                notification.getDeliveryStatus(),
                notification.getMessage(),
                notification.getCreatedAt(),
                notification.getDeliveredAt(),
                notification.isRead(),
                notification.getReadAt()
        );
    }
}