package lk.ac.sab.foodexpress.review.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * REST consumer of RESTAURANT-SERVICE.
 *
 * Pushes the recalculated average back to the service that owns the restaurant
 * record. This is deliberate denormalisation: the restaurant list needs an average
 * rating on every card, and recomputing it across services on every page load would
 * be far more expensive than updating it once per new review.
 *
 * A failure is logged rather than thrown, because the review itself has already
 * been stored and is still correct; only the cached average is briefly stale.
 */
@Component
public class RestaurantRatingClient {

    private static final Logger log = LoggerFactory.getLogger(RestaurantRatingClient.class);
    private static final String SERVICE_URL = "http://RESTAURANT-SERVICE";

    private final RestClient restClient;

    public RestaurantRatingClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record RatingUpdate(BigDecimal average, int count) {}

    /** PUT /api/restaurants/{id}/rating */
    public void pushRating(Long restaurantId, BigDecimal average, int count) {
        try {
            restClient.put()
                    .uri("/api/restaurants/{id}/rating", restaurantId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(new RatingUpdate(average, count))
                    .retrieve()
                    .toBodilessEntity();

            log.info("restaurant-service updated restaurant {} to {} stars from {} reviews",
                    restaurantId, average, count);

        } catch (Exception ex) {
            log.warn("Could not push the new rating for restaurant {}: {}", restaurantId, ex.getMessage());
        }
    }
}
