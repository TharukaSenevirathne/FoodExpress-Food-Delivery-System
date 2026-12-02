package lk.ac.sab.foodexpress.restaurant.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** A single dish on a restaurant menu. */
@Entity
@Table(name = "menu_item")
public class MenuItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 400)
    private String description;

    /** Free-text grouping shown as a tab on the menu page, for example "Rice and Curry". */
    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false)
    private boolean vegetarian = false;

    protected MenuItem() {
        // required by JPA
    }

    public MenuItem(String name, String description, String category,
                    BigDecimal price, String imageUrl, boolean vegetarian) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.imageUrl = imageUrl;
        this.vegetarian = vegetarian;
    }

    public Long getId() { return id; }
    public Restaurant getRestaurant() { return restaurant; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public BigDecimal getPrice() { return price; }
    public String getImageUrl() { return imageUrl; }
    public boolean isAvailable() { return available; }
    public boolean isVegetarian() { return vegetarian; }

    void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setCategory(String category) { this.category = category; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setAvailable(boolean available) { this.available = available; }
    public void setVegetarian(boolean vegetarian) { this.vegetarian = vegetarian; }
}
