package lk.ac.sab.foodexpress.order.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * REST consumer of USER-SERVICE.
 *
 * order-service knows the id of the customer from the JWT the gateway validated, but
 * not their name or telephone number. Rather than duplicating profile data in the
 * order database, it asks the service that owns it.
 *
 * GET /api/users/{id}/summary returns only the few non-sensitive fields an order
 * needs, which is why that endpoint exists separately from the full profile.
 */
@Component
public class UserClient {

    private static final Logger log = LoggerFactory.getLogger(UserClient.class);
    private static final String SERVICE_URL = "http://USER-SERVICE";

    private final RestClient restClient;

    public UserClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record UserSummary(Long id, String fullName, String email, String phone, String role) {}

    /**
     * Empty rather than an exception when the lookup fails: a missing telephone
     * number is not a good reason to refuse an order that is otherwise valid.
     */
    public Optional<UserSummary> findSummary(Long userId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/users/{id}/summary", userId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(UserSummary.class));

        } catch (Exception ex) {
            log.warn("Could not read the profile of user {} from user-service: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }
}
