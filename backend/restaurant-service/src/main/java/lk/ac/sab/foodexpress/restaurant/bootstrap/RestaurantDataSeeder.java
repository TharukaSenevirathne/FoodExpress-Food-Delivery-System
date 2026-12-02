package lk.ac.sab.foodexpress.restaurant.bootstrap;

import lk.ac.sab.foodexpress.restaurant.domain.MenuItem;
import lk.ac.sab.foodexpress.restaurant.domain.Restaurant;
import lk.ac.sab.foodexpress.restaurant.domain.RestaurantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Demonstration catalogue, loaded once into an empty database.
 *
 * The ownerId values match the RESTAURANT_OWNER accounts seeded by user-service
 * (ids 4, 5 and 6), so logging in as owner.spicehut@example.com really does show
 * Spice Hut on the owner dashboard.
 */
@Component
public class RestaurantDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RestaurantDataSeeder.class);

    private final RestaurantRepository restaurants;

    public RestaurantDataSeeder(RestaurantRepository restaurants) {
        this.restaurants = restaurants;
    }

    @Override
    public void run(String... args) {
        if (restaurants.count() > 0) {
            log.info("Restaurant database already contains {} restaurants - skipping seed", restaurants.count());
            return;
        }

        restaurants.save(spiceHut());
        restaurants.save(colomboGrill());
        restaurants.save(oceanBasket());

        log.info("Seeded {} demonstration restaurants with their menus", restaurants.count());
    }

    private Restaurant spiceHut() {
        Restaurant r = new Restaurant(4L, "Spice Hut",
                "Home-style Sri Lankan rice and curry, kottu and short eats, cooked to order.",
                "Sri Lankan", "88 Main Street", "Ratnapura", "0452234567", "/images/restaurants/spice-hut.jpg");
        r.setDeliveryFee(new BigDecimal("150.00"));
        r.setMinOrderAmount(new BigDecimal("500.00"));
        r.setPreparationMinutes(25);

        r.addMenuItem(item("Chicken Kottu", "Godamba roti chopped with chicken, egg and vegetables",
                "Kottu", "1200.00", false));
        r.addMenuItem(item("Rice and Curry", "Red rice with five curries, papadam and sambol",
                "Rice", "950.00", false));
        r.addMenuItem(item("Fish Ambulthiyal", "Sour fish curry slow cooked with goraka",
                "Rice", "1450.00", false));
        r.addMenuItem(item("Vegetable Roti", "Flaky roti stuffed with spiced potato and leeks",
                "Short Eats", "250.00", true));
        r.addMenuItem(item("Egg Hopper", "Bowl-shaped rice flour hopper with a soft egg centre",
                "Short Eats", "180.00", true));
        r.addMenuItem(item("Watalappan", "Steamed jaggery and coconut custard with cashew",
                "Desserts", "450.00", true));
        return r;
    }

    private Restaurant colomboGrill() {
        Restaurant r = new Restaurant(5L, "Colombo Grill",
                "Charcoal grilled meats, ribs and salads served hot from the pit.",
                "BBQ and Grill", "12 Marine Drive", "Colombo", "0112567890", "/images/restaurants/colombo-grill.jpg");
        r.setDeliveryFee(new BigDecimal("250.00"));
        r.setMinOrderAmount(new BigDecimal("1000.00"));
        r.setPreparationMinutes(35);

        r.addMenuItem(item("Grilled Chicken Platter", "Half chicken, grilled vegetables and garlic rice",
                "Grill", "2200.00", false));
        r.addMenuItem(item("BBQ Pork Ribs", "Slow cooked ribs glazed with smoked barbecue sauce",
                "Grill", "2800.00", false));
        r.addMenuItem(item("Devilled Beef", "Wok tossed beef with capsicum, onion and chilli paste",
                "Grill", "1900.00", false));
        r.addMenuItem(item("Garlic Naan", "Tandoor baked naan brushed with garlic butter",
                "Sides", "300.00", true));
        r.addMenuItem(item("Caesar Salad", "Romaine, parmesan and croutons in a classic dressing",
                "Sides", "1100.00", true));
        r.addMenuItem(item("Chocolate Brownie", "Warm brownie served with vanilla ice cream",
                "Desserts", "650.00", true));
        return r;
    }

    private Restaurant oceanBasket() {
        Restaurant r = new Restaurant(6L, "Ocean Basket",
                "Fresh catch of the day from the Negombo lagoon, grilled or curried.",
                "Seafood", "5 Beach Road", "Negombo", "0312278901", "/images/restaurants/ocean-basket.svg");
        r.setDeliveryFee(new BigDecimal("200.00"));
        r.setMinOrderAmount(new BigDecimal("1500.00"));
        r.setPreparationMinutes(30);

        r.addMenuItem(item("Prawn Curry", "Lagoon prawns in a thick coconut milk gravy",
                "Curry", "2400.00", false));
        r.addMenuItem(item("Grilled Seer Fish", "Seer steak marinated in lime, pepper and curry leaf",
                "Grill", "2100.00", false));
        r.addMenuItem(item("Calamari Rings", "Crumbed squid rings with garlic aioli",
                "Starters", "1600.00", false));
        r.addMenuItem(item("Seafood Fried Rice", "Fried rice with prawn, cuttlefish and fish cubes",
                "Rice", "1750.00", false));
        r.addMenuItem(item("Crab Curry", "Whole lagoon crab in a roasted Jaffna curry base",
                "Curry", "3200.00", false));
        r.addMenuItem(item("Fresh Lime Juice", "Lime, mint and soda served chilled",
                "Drinks", "350.00", true));
        return r;
    }

    private MenuItem item(String name, String description, String category, String price, boolean vegetarian) {
        return new MenuItem(name, description, category, new BigDecimal(price), null, vegetarian);
    }
}
