package lk.ac.sab.foodexpress.review.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One rating of one restaurant, tied to the order it came from.
 *
 * orderReference is unique, which is what enforces "one review per order" at the
 * database level rather than only in application code.
 */
@Entity
@Table(name = "review", indexes = {
        @Index(name = "idx_review_restaurant", columnList = "restaurantId"),
        @Index(name = "idx_review_order", columnList = "orderReference", unique = true)
})
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long restaurantId;

    @Column(nullable = false, length = 120)
    private String restaurantName;

    @Column(nullable = false, unique = true, length = 40)
    private String orderReference;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 120)
    private String customerName;

    /** Whole stars, 1 to 5. */
    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String comment;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Review() {
        // required by JPA
    }

    public Review(Long restaurantId, String restaurantName, String orderReference,
                  Long customerId, String customerName, int rating, String comment) {
        this.restaurantId = restaurantId;
        this.restaurantName = restaurantName;
        this.orderReference = orderReference;
        this.customerId = customerId;
        this.customerName = customerName;
        this.rating = rating;
        this.comment = comment;
    }

    public Long getId() { return id; }
    public Long getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
    public String getOrderReference() { return orderReference; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public Instant getCreatedAt() { return createdAt; }

    public void edit(int rating, String comment) {
        this.rating = rating;
        this.comment = comment;
    }
}
