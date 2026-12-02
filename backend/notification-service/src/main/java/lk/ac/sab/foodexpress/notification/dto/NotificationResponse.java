package lk.ac.sab.foodexpress.notification.dto;

import lk.ac.sab.foodexpress.notification.domain.Notification;
import lk.ac.sab.foodexpress.notification.domain.NotificationChannel;

import java.time.Instant;

/** JSON view of a notification. */
public record NotificationResponse(
        Long id,
        Long recipientId,
        String recipientEmail,
        NotificationChannel channel,
        String subject,
        String message,
        String orderReference,
        boolean read,
        Instant createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getRecipientId(), n.getRecipientEmail(), n.getChannel(),
                n.getSubject(), n.getMessage(), n.getOrderReference(), n.isReadFlag(), n.getCreatedAt());
    }
}
