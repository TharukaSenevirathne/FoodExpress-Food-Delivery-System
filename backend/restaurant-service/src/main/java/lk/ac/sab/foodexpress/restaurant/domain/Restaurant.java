package lk.ac.sab.foodexpress.restaurant.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** A restaurant that sells through the platform. */
@Entity
@Table(name = "restaurant")
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The id of the RESTAURANT_OWNER account in user-service that manages this restaurant. */
    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 60)
    private String cuisine;

    @Column(nullable = false, length = 200)
    private String addressLine;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(length = 20)
    private String phone;

    @Column(length = 500)
    private String imageUrl;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee = new BigDecimal("150.00");

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minOrderAmount = new BigDecimal("500.00");

    /** Typical kitchen time, used to estimate the delivery window. */
    @Column(nullable = false)
    private int preparationMinutes = 25;

    @Column(nullable = false)
    private boolean open = true;

    /** Aggregate pushed here by review-service whenever a review is written. */
    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal ratingAverage = BigDecimal.ZERO;

    @Column(nullable = false)
    private int ratingCount = 0;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "restaurant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MenuItem> menuItems = new ArrayList<>();

    protected Restaurant() {
        // required by JPA
    }

    public Restaurant(Long ownerId, String name, String description, String cuisine,
                      String addressLine, String city, String phone, String imageUrl) {
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.cuisine = cuisine;
        this.addressLine = addressLine;
        this.city = city;
        this.phone = phone;
        this.imageUrl = imageUrl;
    }

    public void addMenuItem(MenuItem item) {
        item.setRestaurant(this);
        this.menuItems.add(item);
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCuisine() { return cuisine; }
    public String getAddressLine() { return addressLine; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public String getImageUrl() { return imageUrl; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getMinOrderAmount() { return minOrderAmount; }
    public int getPreparationMinutes() { return preparationMinutes; }
    public boolean isOpen() { return open; }
    public BigDecimal getRatingAverage() { return ratingAverage; }
    public int getRatingCount() { return ratingCount; }
    public Instant getCreatedAt() { return createdAt; }
    public List<MenuItem> getMenuItems() { return menuItems; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
    public void setCity(String city) { this.city = city; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setDeliveryFee(BigDecimal deliveryFee) { this.deliveryFee = deliveryFee; }
    public void setMinOrderAmount(BigDecimal minOrderAmount) { this.minOrderAmount = minOrderAmount; }
    public void setPreparationMinutes(int preparationMinutes) { this.preparationMinutes = preparationMinutes; }
    public void setOpen(boolean open) { this.open = open; }

    public void applyRating(BigDecimal average, int count) {
        this.ratingAverage = average;
        this.ratingCount = count;
    }
}
