package lk.ac.sab.foodexpress.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** One message addressed to one user. */
@Entity
@Table(name = "notification", indexes = {
        @Index(name = "idx_notification_recipient", columnList = "recipientId"),
        @Index(name = "idx_notification_order", columnList = "orderReference")
})
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long recipientId;

    @Column(length = 160)
    private String recipientEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(length = 40)
    private String orderReference;

    /** Named readFlag because READ is a reserved word in several databases. */
    @Column(nullable = false)
    private boolean readFlag = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Notification() {
        // required by JPA
    }

    public Notification(Long recipientId, String recipientEmail, NotificationChannel channel,
                        String subject, String message, String orderReference) {
        this.recipientId = recipientId;
        this.recipientEmail = recipientEmail;
        this.channel = channel;
        this.subject = subject;
        this.message = message;
        this.orderReference = orderReference;
    }

    public void markRead() {
        this.readFlag = true;
    }

    public Long getId() { return id; }
    public Long getRecipientId() { return recipientId; }
    public String getRecipientEmail() { return recipientEmail; }
    public NotificationChannel getChannel() { return channel; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public String getOrderReference() { return orderReference; }
    public boolean isReadFlag() { return readFlag; }
    public Instant getCreatedAt() { return createdAt; }
}
