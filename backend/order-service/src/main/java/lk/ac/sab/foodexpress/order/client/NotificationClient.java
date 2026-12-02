package lk.ac.sab.foodexpress.order.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * REST consumer of NOTIFICATION-SERVICE.
 *
 * Raises the message a customer sees in the bell menu when something happens to
 * their order. Like the delivery call, a failure here is logged and swallowed: a
 * notification that does not arrive must never roll back a paid order.
 */
@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);
    private static final String SERVICE_URL = "http://NOTIFICATION-SERVICE";

    private final RestClient restClient;

    public NotificationClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record NotificationRequest(Long recipientId,
                                      String recipientEmail,
                                      String channel,
                                      String subject,
                                      String message,
                                      String orderReference) {}

    /** POST /api/notifications */
    public void send(NotificationRequest request) {
        try {
            restClient.post()
                    .uri("/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();

            log.info("notification-service accepted a {} notification for user {} about order {}",
                    request.channel(), request.recipientId(), request.orderReference());

        } catch (Exception ex) {
            log.warn("Could not send the notification for order {}: {}",
                    request.orderReference(), ex.getMessage());
        }
    }
}
