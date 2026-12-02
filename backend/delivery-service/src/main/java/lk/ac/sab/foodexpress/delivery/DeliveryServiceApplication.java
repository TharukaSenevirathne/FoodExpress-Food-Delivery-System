package lk.ac.sab.foodexpress.delivery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * delivery-service - rider assignment and delivery tracking.
 *
 * It is created from, and reports back to, order-service:
 *
 *   order-service  --POST /api/deliveries-->          delivery-service
 *   delivery-service --PUT /api/orders/internal/...--> order-service
 *
 * The second call is what keeps the order status in step with the delivery when a
 * rider collects or hands over the food, without the rider app having to update two
 * services itself.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class DeliveryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DeliveryServiceApplication.class, args);
    }
}
