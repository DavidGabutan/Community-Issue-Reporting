package edu.cit.gabutan.notification.repository;

import edu.cit.gabutan.notification.entity.Notification;
import edu.cit.gabutan.notification.entity.NotificationChannel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipient_IdOrderByCreatedAtDesc(
            Long recipientId);

    List<Notification> findByRecipient_IdAndChannelOrderByCreatedAtDesc(
            Long recipientId,
            NotificationChannel channel
    );

    List<Notification> findByReport_IdOrderByCreatedAtDesc(
            Long reportId);

    long countByRecipient_IdAndChannelAndReadFalse(
            Long recipientId,
            NotificationChannel channel
    );

    Optional<Notification> findByIdAndRecipient_IdAndChannel(
            Long id,
            Long recipientId,
            NotificationChannel channel
    );
}