package lk.ac.sab.foodexpress.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/reviews. */
public record ReviewRequest(

        @NotBlank(message = "orderReference is required, a review must belong to a real order")
        @Size(max = 40)
        String orderReference,

        @Min(value = 1, message = "The rating must be between 1 and 5 stars")
        @Max(value = 5, message = "The rating must be between 1 and 5 stars")
        int rating,

        @Size(max = 1000, message = "The comment must be at most 1000 characters")
        String comment) {
}
