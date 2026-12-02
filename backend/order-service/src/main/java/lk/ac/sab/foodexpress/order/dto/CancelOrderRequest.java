package lk.ac.sab.foodexpress.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/orders/{id}/cancel. */
public record CancelOrderRequest(

        @NotBlank(message = "A cancellation reason is required")
        @Size(max = 255, message = "The reason must be at most 255 characters")
        String reason) {
}
