package lk.ac.sab.foodexpress.notification.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.notification.domain.Notification;
import lk.ac.sab.foodexpress.notification.domain.NotificationChannel;
import lk.ac.sab.foodexpress.notification.domain.NotificationRepository;
import lk.ac.sab.foodexpress.notification.dto.NotificationRequest;
import lk.ac.sab.foodexpress.notification.dto.NotificationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Stores notifications and simulates sending them. */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    /**
     * Called service to service by order-service and delivery-service.
     *
     * In a production system dispatch() would hand the message to an SMTP server or
     * an SMS gateway. Here it writes to the log, which is enough to show during the
     * demonstration that the call really arrived.
     */
    @Transactional
    public NotificationResponse create(NotificationRequest request) {
        NotificationChannel channel = request.channel() == null
                ? NotificationChannel.IN_APP
                : request.channel();

        Notification notification = new Notification(
                request.recipientId(),
                request.recipientEmail(),
                channel,
                request.subject().trim(),
                request.message().trim(),
                request.orderReference());

        Notification saved = notifications.save(notification);
        dispatch(saved);

        return NotificationResponse.from(saved);
    }

    /** The simulated outbound send. */
    private void dispatch(Notification notification) {
        log.info("[{}] to user {} ({}): {} - {}",
                notification.getChannel(),
                notification.getRecipientId(),
                notification.getRecipientEmail() == null ? "no address" : notification.getRecipientEmail(),
                notification.getSubject(),
                notification.getMessage());
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findMine(CallerContext caller) {
        return notifications.findByRecipientIdOrderByIdDesc(caller.userId()).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(CallerContext caller) {
        return notifications.countByRecipientIdAndReadFlagFalse(caller.userId());
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findByOrderReference(String orderReference, CallerContext caller) {
        return notifications.findByOrderReferenceOrderByIdDesc(orderReference).stream()
                .filter(n -> caller.isAdmin() || n.getRecipientId().equals(caller.userId()))
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findAll(CallerContext caller) {
        caller.requireRole(UserRole.ADMIN);
        return notifications.findAllByOrderByIdDesc().stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(Long id, CallerContext caller) {
        Notification notification = notifications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));

        if (!caller.isAdmin() && !notification.getRecipientId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only read your own notifications");
        }

        notification.markRead();
        return NotificationResponse.from(notifications.save(notification));
    }

    @Transactional
    public int markAllRead(CallerContext caller) {
        return notifications.markAllRead(caller.userId());
    }
}
