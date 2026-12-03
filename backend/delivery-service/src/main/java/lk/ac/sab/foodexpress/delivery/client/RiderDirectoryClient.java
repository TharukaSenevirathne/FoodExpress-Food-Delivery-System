package lk.ac.sab.foodexpress.delivery.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * REST consumer of USER-SERVICE, used to put a rider name on a delivery card
 * instead of a bare numeric id.
 */
@Component
public class RiderDirectoryClient {

    private static final Logger log = LoggerFactory.getLogger(RiderDirectoryClient.class);
    private static final String SERVICE_URL = "http://USER-SERVICE";

    private final RestClient restClient;

    public RiderDirectoryClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record RiderSummary(Long id, String fullName, String email, String phone, String role, boolean active) {}

    public Optional<RiderSummary> findRider(Long riderId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/users/{id}/summary", riderId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(RiderSummary.class));

        } catch (Exception ex) {
            log.warn("Could not read rider {} from user-service: {}", riderId, ex.getMessage());
            return Optional.empty();
        }
    }
}
