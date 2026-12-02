package lk.ac.sab.foodexpress.order.domain;

import java.util.Set;

/**
 * The life cycle of an order.
 *
 * Each constant knows which states it may legally move to, so an invalid transition
 * is rejected with HTTP 409 instead of corrupting the order.
 */
public enum OrderStatus {

    /** Created, but the SOAP payment call has not completed yet. */
    PENDING_PAYMENT,

    /** The payment service declined the payment. Terminal. */
    PAYMENT_FAILED,

    /** Paid (or cash on delivery accepted) and sent to the restaurant. */
    CONFIRMED,

    /** The restaurant accepted the order and started cooking. */
    PREPARING,

    /** Cooked and waiting for a rider. */
    READY_FOR_PICKUP,

    /** A rider collected the order. */
    OUT_FOR_DELIVERY,

    /** Handed to the customer. Terminal. */
    DELIVERED,

    /** Cancelled by the customer, the restaurant or an admin. Terminal. */
    CANCELLED;

    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING_PAYMENT -> Set.of(CONFIRMED, PAYMENT_FAILED, CANCELLED);
            case CONFIRMED -> Set.of(PREPARING, CANCELLED);
            case PREPARING -> Set.of(READY_FOR_PICKUP, CANCELLED);
            case READY_FOR_PICKUP -> Set.of(OUT_FOR_DELIVERY, CANCELLED);
            case OUT_FOR_DELIVERY -> Set.of(DELIVERED);
            case PAYMENT_FAILED, DELIVERED, CANCELLED -> Set.of();
        };
    }

    public boolean canMoveTo(OrderStatus target) {
        return allowedNext().contains(target);
    }

    public boolean isTerminal() {
        return allowedNext().isEmpty();
    }
}
