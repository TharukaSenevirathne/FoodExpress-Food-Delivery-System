package lk.ac.sab.foodexpress.restaurant.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Body of PUT /api/restaurants/{id}/rating.
 *
 * Pushed by review-service after a review is created, so the restaurant list can
 * show an average rating without a cross-service join at read time.
 */
public record RatingUpdateRequest(

        @NotNull(message = "average is required")
        @DecimalMin(value = "0.0", message = "Average rating cannot be negative")
        @DecimalMax(value = "5.0", message = "Average rating cannot exceed 5")
        BigDecimal average,

        @Min(value = 0, message = "Review count cannot be negative")
        int count) {
}
