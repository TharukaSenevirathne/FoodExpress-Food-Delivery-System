package lk.ac.sab.foodexpress.order.dto;

import lk.ac.sab.foodexpress.order.domain.CustomerOrder;
import lk.ac.sab.foodexpress.order.domain.OrderItem;
import lk.ac.sab.foodexpress.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** The JSON view of an order returned to the client. */
public record OrderResponse(
        Long id,
        String orderReference,
        Long customerId,
        String customerName,
        String customerPhone,
        Long restaurantId,
        String restaurantName,
        String deliveryAddress,
        String deliveryNote,
        OrderStatus status,
        List<OrderStatus> allowedNextStatuses,
        BigDecimal itemsTotal,
        BigDecimal deliveryFee,
        BigDecimal serviceCharge,
        BigDecimal totalAmount,
        String paymentMethod,
        String paymentStatus,
        String paymentTransactionId,
        String paymentMessage,
        /** True when the raw SOAP XML of the payment call is available for inspection. */
        boolean soapTraceAvailable,
        int estimatedMinutes,
        Instant placedAt,
        Instant updatedAt,
        String cancellationReason,
        List<Item> items) {

    public record Item(Long menuItemId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {

        static Item from(OrderItem item) {
            return new Item(item.getMenuItemId(), item.getName(),
                    item.getUnitPrice(), item.getQuantity(), item.getLineTotal());
        }
    }

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderReference(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getRestaurantId(),
                order.getRestaurantName(),
                order.getDeliveryAddress(),
                order.getDeliveryNote(),
                order.getStatus(),
                List.copyOf(order.getStatus().allowedNext()),
                order.getItemsTotal(),
                order.getDeliveryFee(),
                order.getServiceCharge(),
                order.getTotalAmount(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentTransactionId(),
                order.getPaymentMessage(),
                order.getSoapRequestXml() != null,
                order.getEstimatedMinutes(),
                order.getPlacedAt(),
                order.getUpdatedAt(),
                order.getCancellationReason(),
                order.getItems().stream().map(Item::from).toList());
    }
}
