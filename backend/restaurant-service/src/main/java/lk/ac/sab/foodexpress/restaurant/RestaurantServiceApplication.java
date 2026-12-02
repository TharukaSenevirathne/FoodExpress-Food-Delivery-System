package lk.ac.sab.foodexpress.restaurant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * restaurant-service - the catalogue of the platform.
 *
 * Two things make this service interesting for IS 7108:
 *
 *  1. Content negotiation. Every read endpoint can return the same resource as
 *     JSON or as XML; the client chooses with the HTTP Accept header. This is the
 *     clearest demonstration of "JSON or XML for data exchange" in the project.
 *
 *  2. It is consumed by another service. order-service calls
 *     POST /api/restaurants/{id}/menu/validate during checkout to obtain the
 *     authoritative prices, instead of trusting the prices sent by the browser.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class RestaurantServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RestaurantServiceApplication.class, args);
    }
}
