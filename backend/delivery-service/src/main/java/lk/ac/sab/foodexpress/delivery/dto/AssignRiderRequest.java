package lk.ac.sab.foodexpress.delivery.dto;

import jakarta.validation.constraints.NotNull;

/** Request payload used by staff/admins to assign a delivery job to a rider. */
public record AssignRiderRequest(
        @NotNull(message = "Rider id is required")
        Long riderId) {
}
