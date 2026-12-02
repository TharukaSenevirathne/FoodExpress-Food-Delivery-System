package lk.ac.sab.foodexpress.review.dto;

import lk.ac.sab.foodexpress.review.domain.Review;

import java.time.Instant;

/** JSON view of a review. */
public record ReviewResponse(
        Long id,
        Long restaurantId,
        String restaurantName,
        String orderReference,
        Long customerId,
        String customerName,
        int rating,
        String comment,
        Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(), review.getRestaurantId(), review.getRestaurantName(),
                review.getOrderReference(), review.getCustomerId(), review.getCustomerName(),
                review.getRating(), review.getComment(), review.getCreatedAt());
    }
}
