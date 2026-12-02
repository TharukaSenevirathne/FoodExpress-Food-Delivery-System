package lk.ac.sab.foodexpress.review.client;

import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.common.web.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * REST consumer of ORDER-SERVICE.
 *
 * Reviews are only worth anything if they come from real customers, so before a
 * rating is stored this client fetches the order it refers to and the service
 * checks three things: the order belongs to the reviewer, it was delivered, and the
 * restaurant being rated is the one that cooked it.
 */
@Component
public class OrderVerificationClient {

    private static final Logger log = LoggerFactory.getLogger(OrderVerificationClient.class);
    private static final String SERVICE_URL = "http://ORDER-SERVICE";

    private final RestClient restClient;

    public OrderVerificationClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record OrderSummary(Long id, String orderReference, Long customerId, String customerName,
                               Long restaurantId, String restaurantName, String status) {}

    /** GET /api/orders/internal/{reference}/summary */
    public OrderSummary findOrder(String orderReference) {
        try {
            OrderSummary summary = restClient.get()
                    .uri("/api/orders/internal/{reference}/summary", orderReference)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, res) -> {
                        throw new ResourceNotFoundException("No order found with reference " + orderReference);
                    })
                    .body(OrderSummary.class);

            if (summary == null) {
                throw new ServiceUnavailableException("order-service returned an empty response");
            }

            log.info("Verified order {} for review: customer={} restaurant={} status={}",
                    orderReference, summary.customerId(), summary.restaurantId(), summary.status());
            return summary;

        } catch (ResourceAccessException ex) {
            throw new ServiceUnavailableException(
                    "The order service could not be reached, so the review cannot be verified.", ex);
        }
    }
}
