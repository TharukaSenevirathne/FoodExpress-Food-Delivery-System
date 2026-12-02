package lk.ac.sab.foodexpress.review.dto;

import java.math.BigDecimal;
import java.util.List;

/** Aggregate shown at the top of a restaurant page. */
public record RestaurantRatingSummary(
        Long restaurantId,
        BigDecimal average,
        long count,
        List<ReviewResponse> reviews) {
}
