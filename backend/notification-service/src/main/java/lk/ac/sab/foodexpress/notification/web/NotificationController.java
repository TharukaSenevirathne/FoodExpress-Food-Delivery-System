package lk.ac.sab.foodexpress.notification.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.notification.dto.NotificationRequest;
import lk.ac.sab.foodexpress.notification.dto.NotificationResponse;
import lk.ac.sab.foodexpress.notification.service.NotificationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Notification resources.
 *
 *   POST  /api/notifications                  raise one (called by other services)
 *   GET   /api/notifications/mine             the inbox of the signed-in user
 *   GET   /api/notifications/unread-count     badge number for the bell icon
 *   PATCH /api/notifications/{id}/read        mark one as read
 *   PATCH /api/notifications/read-all         mark the whole inbox as read
 *   GET   /api/notifications/order/{ref}      everything sent about one order
 *   GET   /api/notifications                  everything (admin)
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Service to service: no JWT and therefore no CallerContext. */
    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<NotificationResponse> create(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse created = notificationService.create(request);
        return ResponseEntity.created(URI.create("/api/notifications/" + created.id())).body(created);
    }

    @GetMapping(value = "/mine", produces = JSON)
    public List<NotificationResponse> mine(CallerContext caller) {
        return notificationService.findMine(caller);
    }

    @GetMapping(value = "/unread-count", produces = JSON)
    public Map<String, Long> unreadCount(CallerContext caller) {
        return Map.of("unread", notificationService.unreadCount(caller));
    }

    @PatchMapping(value = "/{id}/read", produces = JSON)
    public NotificationResponse markRead(@PathVariable Long id, CallerContext caller) {
        return notificationService.markRead(id, caller);
    }

    @PatchMapping(value = "/read-all", produces = JSON)
    public Map<String, Integer> markAllRead(CallerContext caller) {
        return Map.of("updated", notificationService.markAllRead(caller));
    }

    @GetMapping(value = "/order/{reference}", produces = JSON)
    public List<NotificationResponse> byOrder(@PathVariable String reference, CallerContext caller) {
        return notificationService.findByOrderReference(reference, caller);
    }

    @GetMapping(produces = JSON)
    public List<NotificationResponse> all(CallerContext caller) {
        return notificationService.findAll(caller);
    }
}
