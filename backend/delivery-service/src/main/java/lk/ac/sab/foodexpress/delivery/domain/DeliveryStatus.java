package lk.ac.sab.foodexpress.delivery.domain;

/** The life cycle of a delivery job. */
public enum DeliveryStatus {

    /** Created by order-service, waiting for a rider to accept it. */
    PENDING_ASSIGNMENT,

    /** A rider accepted the job and is on the way to the restaurant. */
    ASSIGNED,

    /** The rider collected the food and is on the way to the customer. */
    PICKED_UP,

    /** Handed over. Terminal. */
    DELIVERED,

    /** The order was cancelled. Terminal. */
    CANCELLED
}
