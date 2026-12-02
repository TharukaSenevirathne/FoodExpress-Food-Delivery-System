package lk.ac.sab.foodexpress.order.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * REST consumer of DELIVERY-SERVICE.
 *
 * Called once an order has been paid for, to create the delivery job that riders
 * see on their dashboard.
 *
 * Unlike the restaurant and payment calls, a failure here does not fail the order.
 * The customer has already been charged and the restaurant is already cooking, so
 * the order stands and the delivery can be created again later. The method returns
 * false instead of throwing, and the problem is logged.
 */
@Component
public class DeliveryClient {

    private static final Logger log = LoggerFactory.getLogger(DeliveryClient.class);
    private static final String SERVICE_URL = "http://DELIVERY-SERVICE";

    private final RestClient restClient;

    public DeliveryClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl(SERVICE_URL).build();
    }

    public record CreateDeliveryRequest(String orderReference,
                                        Long orderId,
                                        Long customerId,
                                        String customerName,
                                        String customerPhone,
                                        Long restaurantId,
                                        String restaurantName,
                                        String pickupAddress,
                                        String dropoffAddress,
                                        int estimatedMinutes) {}

    public record CreateDeliveryResponse(Long id, String orderReference, String status) {}

    /** POST /api/deliveries - returns true when the delivery job was created. */
    public boolean createDelivery(CreateDeliveryRequest request) {
        try {
            CreateDeliveryResponse response = restClient.post()
                    .uri("/api/deliveries")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(CreateDeliveryResponse.class);

            log.info("delivery-service created delivery {} for order {}",
                    response == null ? "?" : response.id(), request.orderReference());
            return true;

        } catch (Exception ex) {
            log.warn("Could not create the delivery job for order {}: {}",
                    request.orderReference(), ex.getMessage());
            return false;
        }
    }
}
