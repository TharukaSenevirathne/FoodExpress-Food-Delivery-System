package lk.ac.sab.foodexpress.delivery.dto;

import lk.ac.sab.foodexpress.delivery.domain.Delivery;
import lk.ac.sab.foodexpress.delivery.domain.DeliveryStatus;

import java.time.Instant;

/** JSON view of a delivery job. */
public record DeliveryResponse(
        Long id,
        String orderReference,
        Long orderId,
        Long customerId,
        String customerName,
        String customerPhone,
        Long restaurantId,
        String restaurantName,
        String pickupAddress,
        String dropoffAddress,
        DeliveryStatus status,
        Long riderId,
        String riderName,
        int estimatedMinutes,
        Instant createdAt,
        Instant assignedAt,
        Instant pickedUpAt,
        Instant deliveredAt,
        String cancellationReason) {

    public static DeliveryResponse from(Delivery delivery) {
        return new DeliveryResponse(
                delivery.getId(),
                delivery.getOrderReference(),
                delivery.getOrderId(),
                delivery.getCustomerId(),
                delivery.getCustomerName(),
                delivery.getCustomerPhone(),
                delivery.getRestaurantId(),
                delivery.getRestaurantName(),
                delivery.getPickupAddress(),
                delivery.getDropoffAddress(),
                delivery.getStatus(),
                delivery.getRiderId(),
                delivery.getRiderName(),
                delivery.getEstimatedMinutes(),
                delivery.getCreatedAt(),
                delivery.getAssignedAt(),
                delivery.getPickedUpAt(),
                delivery.getDeliveredAt(),
                delivery.getCancellationReason());
    }
}
