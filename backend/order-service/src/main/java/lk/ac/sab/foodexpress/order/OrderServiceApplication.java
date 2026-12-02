package lk.ac.sab.foodexpress.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * order-service - the integration hub of the platform.
 *
 * This is the service to show during the demonstration, because placing a single
 * order exercises every kind of web-service communication in the project:
 *
 *   1. It RECEIVES a RESTful JSON request from the React client (through the gateway).
 *   2. It CALLS restaurant-service over REST/JSON to re-price the basket.
 *   3. It CALLS payment-service over SOAP/XML to authorise the payment.
 *   4. It CALLS delivery-service over REST/JSON to create the delivery job.
 *   5. It CALLS notification-service over REST/JSON to tell the customer.
 *
 * Every one of those outbound calls finds its target through Eureka by service name,
 * never by host and port.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class OrderServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
