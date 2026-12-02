package lk.ac.sab.foodexpress.order.client;

import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.common.web.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/**
 * REST consumer of RESTAURANT-SERVICE.
 *
 * This is the call that makes the checkout trustworthy. The browser sends menu item
 * ids and quantities; it does NOT get to say what anything costs. order-service
 * forwards only the ids to restaurant-service and uses the prices that come back.
 *
 * Request  (JSON): {"lines":[{"menuItemId":1,"quantity":2}]}
 * Response (JSON): the same lines priced from the restaurant database, plus the
 *                  delivery fee and a list of problems if any line is unusable.
 */
@Component
public class RestaurantClient {

    private static final Logger log = LoggerFactory.getLogger(RestaurantClient.class);
    private static final String SERVICE_URL = "http://RESTAURANT-SERVICE";

    private final RestClient restClient;

    public RestaurantClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    // ------------------------------------------------- the inter-service DTOs

    public record ValidationLine(Long menuItemId, int quantity) {}

    public record ValidationRequest(List<ValidationLine> lines) {}

    public record ValidatedLine(Long menuItemId, String name, BigDecimal unitPrice,
                                int quantity, BigDecimal lineTotal, boolean available) {}

    public record ValidationResponse(Long restaurantId,
                                     String restaurantName,
                                     boolean restaurantOpen,
                                     BigDecimal deliveryFee,
                                     BigDecimal minOrderAmount,
                                     int preparationMinutes,
                                     BigDecimal itemsTotal,
                                     List<ValidatedLine> lines,
                                     List<String> problems) {}

    // --------------------------------------------------------------- the call

    /**
     * POST /api/restaurants/{restaurantId}/menu/validate
     *
     * POST rather than GET even though nothing is created: the basket is a structured
     * document that belongs in a request body, not in a query string.
     */
    public ValidationResponse validateBasket(Long restaurantId, List<ValidationLine> lines) {
        try {
            ValidationResponse response = restClient.post()
                    .uri("/api/restaurants/{restaurantId}/menu/validate", restaurantId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(new ValidationRequest(lines))
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, res) -> {
                        throw new ResourceNotFoundException("Restaurant", restaurantId);
                    })
                    .body(ValidationResponse.class);

            if (response == null) {
                throw new ServiceUnavailableException("restaurant-service returned an empty response");
            }

            log.info("restaurant-service priced {} line(s) for restaurant {} at LKR {}",
                    response.lines().size(), restaurantId, response.itemsTotal());
            return response;

        } catch (ResourceAccessException ex) {
            // Connection refused or timed out: the service is down or unreachable.
            throw new ServiceUnavailableException(
                    "The restaurant service could not be reached. Please make sure restaurant-service is running.", ex);
        }
    }
}
