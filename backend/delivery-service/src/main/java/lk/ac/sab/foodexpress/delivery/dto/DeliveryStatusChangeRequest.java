package lk.ac.sab.foodexpress.delivery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.ac.sab.foodexpress.delivery.domain.DeliveryStatus;

/** Body of PATCH /api/deliveries/{id}/status. */
public record DeliveryStatusChangeRequest(

        @NotNull(message = "status is required (PICKED_UP, DELIVERED or CANCELLED)")
        DeliveryStatus status,

        @Size(max = 255)
        String reason) {
}
