package lk.ac.sab.foodexpress.delivery.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** A delivery job created for a confirmed order. */
@Entity
@Table(name = "delivery", indexes = {
        @Index(name = "idx_delivery_reference", columnList = "orderReference", unique = true),
        @Index(name = "idx_delivery_rider", columnList = "riderId")
})
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String orderReference;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(length = 20)
    private String customerPhone;

    @Column(nullable = false)
    private Long restaurantId;

    @Column(nullable = false, length = 120)
    private String restaurantName;

    @Column(nullable = false, length = 255)
    private String pickupAddress;

    @Column(nullable = false, length = 255)
    private String dropoffAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private DeliveryStatus status = DeliveryStatus.PENDING_ASSIGNMENT;

    /** Null until a rider accepts the job. */
    private Long riderId;

    @Column(length = 120)
    private String riderName;

    @Column(nullable = false)
    private int estimatedMinutes = 45;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant assignedAt;
    private Instant pickedUpAt;
    private Instant deliveredAt;

    @Column(length = 255)
    private String cancellationReason;

    protected Delivery() {
        // required by JPA
    }

    public Delivery(String orderReference, Long orderId, Long customerId, String customerName,
                    String customerPhone, Long restaurantId, String restaurantName,
                    String pickupAddress, String dropoffAddress, int estimatedMinutes) {
        this.orderReference = orderReference;
        this.orderId = orderId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.restaurantId = restaurantId;
        this.restaurantName = restaurantName;
        this.pickupAddress = pickupAddress;
        this.dropoffAddress = dropoffAddress;
        this.estimatedMinutes = estimatedMinutes;
    }

    public void assignTo(Long riderId, String riderName) {
        this.riderId = riderId;
        this.riderName = riderName;
        this.status = DeliveryStatus.ASSIGNED;
        this.assignedAt = Instant.now();
    }

    public void markPickedUp() {
        this.status = DeliveryStatus.PICKED_UP;
        this.pickedUpAt = Instant.now();
    }

    public void markDelivered() {
        this.status = DeliveryStatus.DELIVERED;
        this.deliveredAt = Instant.now();
    }

    public void cancel(String reason) {
        this.status = DeliveryStatus.CANCELLED;
        this.cancellationReason = reason;
    }

    public Long getId() { return id; }
    public String getOrderReference() { return orderReference; }
    public Long getOrderId() { return orderId; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public Long getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
    public String getPickupAddress() { return pickupAddress; }
    public String getDropoffAddress() { return dropoffAddress; }
    public DeliveryStatus getStatus() { return status; }
    public Long getRiderId() { return riderId; }
    public String getRiderName() { return riderName; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getAssignedAt() { return assignedAt; }
    public Instant getPickedUpAt() { return pickedUpAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public String getCancellationReason() { return cancellationReason; }
}
