package lk.ac.sab.foodexpress.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.ac.sab.foodexpress.order.domain.OrderStatus;

/** Body of PATCH /api/orders/{id}/status. */
public record StatusChangeRequest(

        @NotNull(message = "status is required")
        OrderStatus status,

        @Size(max = 255, message = "The reason must be at most 255 characters")
        String reason) {
}
