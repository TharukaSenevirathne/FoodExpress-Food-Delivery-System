package lk.ac.sab.foodexpress.delivery.client;

import lk.ac.sab.foodexpress.common.web.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * REST consumer of ORDER-SERVICE.
 *
 * When a rider collects the food or hands it over, the delivery status changes here
 * and the order status has to follow. Rather than making the rider app update two
 * services, delivery-service pushes the new state to order-service itself.
 *
 *   PICKED_UP  ->  the order becomes OUT_FOR_DELIVERY
 *   DELIVERED  ->  the order becomes DELIVERED
 *
 * The endpoint it calls lives under /api/orders/internal and is not routed by the
 * gateway, so it is only reachable service to service.
 *
 * Two kinds of failure are handled differently, and the distinction matters:
 *
 *   order-service REFUSES the transition (HTTP 409) - the domain says no, for
 *       example the restaurant has not marked the food ready yet. The exception is
 *       propagated so the delivery is NOT updated either and the two services stay
 *       consistent. The rider sees the reason.
 *
 *   order-service cannot be REACHED - infrastructure, not domain. The delivery did
 *       really happen, so refusing the rider would be worse than being briefly out
 *       of step. This is logged and the delivery update proceeds.
 */
@Component
public class OrderStatusClient {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusClient.class);
    private static final String SERVICE_URL = "http://ORDER-SERVICE";

    private final RestClient restClient;

    public OrderStatusClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    /**
     * @return true when order-service accepted the new status, false when it could
     *         not be reached
     * @throws BusinessRuleException when order-service refused the transition
     */
    public boolean pushOrderStatus(String orderReference, String orderStatus) {
        try {
            restClient.put()
                    .uri("/api/orders/internal/{reference}/status", orderReference)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of("status", orderStatus))
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.CONFLICT.value(), (request, response) -> {
                        throw new BusinessRuleException(readMessage(response.getBody()));
                    })
                    .toBodilessEntity();

            log.info("order-service moved order {} to {}", orderReference, orderStatus);
            return true;

        } catch (ResourceAccessException ex) {
            log.warn("order-service is unreachable, order {} was not moved to {}: {}",
                    orderReference, orderStatus, ex.getMessage());
            return false;
        }
    }

    /** Pulls the "message" field out of the standard error body of the platform. */
    private String readMessage(java.io.InputStream body) {
        try {
            String json = new String(body.readAllBytes(), StandardCharsets.UTF_8);
            int start = json.indexOf("\"message\":\"");
            if (start < 0) {
                return "order-service refused the status change";
            }
            start = start + "\"message\":\"".length();
            int end = json.indexOf('"', start);
            return end < 0 ? "order-service refused the status change" : json.substring(start, end);

        } catch (IOException ex) {
            return "order-service refused the status change";
        }
    }
}
