package lk.ac.sab.foodexpress.order.dto;

import lk.ac.sab.foodexpress.order.domain.CustomerOrder;
import lk.ac.sab.foodexpress.order.domain.OrderStatus;

/**
 * A deliberately small view of an order, published for other services.
 *
 * review-service uses it to check that the person writing a review really did buy
 * the food: the order must belong to them, be for the restaurant they are rating,
 * and have reached DELIVERED.
 */
public record OrderSummaryResponse(
        Long id,
        String orderReference,
        Long customerId,
        String customerName,
        Long restaurantId,
        String restaurantName,
        OrderStatus status) {

    public static OrderSummaryResponse from(CustomerOrder order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderReference(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getRestaurantId(),
                order.getRestaurantName(),
                order.getStatus());
    }
}
