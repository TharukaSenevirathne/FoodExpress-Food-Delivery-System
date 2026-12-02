package lk.ac.sab.foodexpress.delivery.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/deliveries, sent by order-service once an order is paid for.
 *
 * Everything the rider needs is copied in, so delivery-service never has to call
 * back to order-service or restaurant-service just to render a job card.
 */
public record CreateDeliveryRequest(

        @NotBlank(message = "orderReference is required")
        @Size(max = 40)
        String orderReference,

        @NotNull(message = "orderId is required")
        Long orderId,

        @NotNull(message = "customerId is required")
        Long customerId,

        @NotBlank(message = "customerName is required")
        @Size(max = 120)
        String customerName,

        @Size(max = 20)
        String customerPhone,

        @NotNull(message = "restaurantId is required")
        Long restaurantId,

        @NotBlank(message = "restaurantName is required")
        @Size(max = 120)
        String restaurantName,

        @NotBlank(message = "pickupAddress is required")
        @Size(max = 255)
        String pickupAddress,

        @NotBlank(message = "dropoffAddress is required")
        @Size(max = 255)
        String dropoffAddress,

        @Min(value = 1, message = "estimatedMinutes must be positive")
        int estimatedMinutes) {
}
