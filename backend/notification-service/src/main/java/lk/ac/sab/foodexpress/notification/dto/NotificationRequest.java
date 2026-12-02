package lk.ac.sab.foodexpress.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.ac.sab.foodexpress.notification.domain.NotificationChannel;

/** Body of POST /api/notifications, sent by other services. */
public record NotificationRequest(

        @NotNull(message = "recipientId is required")
        Long recipientId,

        @Size(max = 160)
        String recipientEmail,

        /** Defaults to IN_APP when the caller does not say. */
        NotificationChannel channel,

        @NotBlank(message = "subject is required")
        @Size(max = 150, message = "The subject must be at most 150 characters")
        String subject,

        @NotBlank(message = "message is required")
        @Size(max = 1000, message = "The message must be at most 1000 characters")
        String message,

        @Size(max = 40)
        String orderReference) {
}
