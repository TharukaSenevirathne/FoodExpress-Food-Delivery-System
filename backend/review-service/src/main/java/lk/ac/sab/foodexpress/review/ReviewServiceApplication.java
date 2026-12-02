package lk.ac.sab.foodexpress.review;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * review-service - restaurant ratings written by customers.
 *
 * It consumes two other services over REST:
 *
 *   ORDER-SERVICE      to verify that the reviewer really received the order they
 *                      are rating, which is what stops anyone rating a restaurant
 *                      they never bought from.
 *
 *   RESTAURANT-SERVICE to push the recalculated average rating back, so the
 *                      restaurant list can be sorted by rating without a
 *                      cross-service join at read time.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class ReviewServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ReviewServiceApplication.class, args);
    }
}
