package lk.ac.sab.foodexpress.restaurant.service;

import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.restaurant.domain.MenuItem;
import lk.ac.sab.foodexpress.restaurant.domain.MenuItemRepository;
import lk.ac.sab.foodexpress.restaurant.domain.Restaurant;
import lk.ac.sab.foodexpress.restaurant.domain.RestaurantRepository;
import lk.ac.sab.foodexpress.restaurant.dto.MenuValidationRequest;
import lk.ac.sab.foodexpress.restaurant.dto.MenuValidationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The server side of the most important inter-service call in the project.
 *
 * When a customer checks out, order-service does NOT trust the prices the browser
 * sent. It calls this service with nothing but the menu item ids and quantities, and
 * this class answers with the price currently stored in the restaurant database.
 *
 * Anything that would make the order invalid - an unknown dish, a dish belonging to a
 * different restaurant, a sold-out dish, a closed restaurant - is reported back in
 * the "problems" list so order-service can reject the checkout with a clear message.
 */
@Service
public class MenuValidationService {

    private static final Logger log = LoggerFactory.getLogger(MenuValidationService.class);

    private final RestaurantRepository restaurants;
    private final MenuItemRepository menuItems;

    public MenuValidationService(RestaurantRepository restaurants, MenuItemRepository menuItems) {
        this.restaurants = restaurants;
        this.menuItems = menuItems;
    }

    @Transactional(readOnly = true)
    public MenuValidationResponse validate(Long restaurantId, MenuValidationRequest request) {

        Restaurant restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));

        List<String> problems = new ArrayList<>();
        if (!restaurant.isOpen()) {
            problems.add(restaurant.getName() + " is currently closed and cannot accept orders");
        }

        // Merge duplicate lines first, so ordering the same dish twice becomes quantity 2.
        Map<Long, Integer> quantityByItemId = new LinkedHashMap<>();
        for (MenuValidationRequest.Line line : request.lines()) {
            quantityByItemId.merge(line.menuItemId(), line.quantity(), Integer::sum);
        }

        Map<Long, MenuItem> itemsById = menuItems.findByIdIn(List.copyOf(quantityByItemId.keySet()))
                .stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));

        List<MenuValidationResponse.ValidatedLine> validated = new ArrayList<>();
        BigDecimal itemsTotal = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : quantityByItemId.entrySet()) {
            Long itemId = entry.getKey();
            int quantity = entry.getValue();
            MenuItem item = itemsById.get(itemId);

            if (item == null) {
                problems.add("Menu item " + itemId + " does not exist");
                continue;
            }
            if (!item.getRestaurant().getId().equals(restaurantId)) {
                // One order cannot mix dishes from two restaurants.
                problems.add("Menu item " + itemId + " (" + item.getName() + ") belongs to a different restaurant");
                continue;
            }
            if (!item.isAvailable()) {
                problems.add(item.getName() + " is sold out");
            }

            BigDecimal lineTotal = item.getPrice().multiply(BigDecimal.valueOf(quantity));
            itemsTotal = itemsTotal.add(lineTotal);

            validated.add(new MenuValidationResponse.ValidatedLine(
                    item.getId(), item.getName(), item.getPrice(), quantity, lineTotal, item.isAvailable()));
        }

        if (problems.isEmpty() && itemsTotal.compareTo(restaurant.getMinOrderAmount()) < 0) {
            problems.add("Order total of LKR " + itemsTotal + " is below the minimum of LKR "
                    + restaurant.getMinOrderAmount() + " for " + restaurant.getName());
        }

        log.info("Validated {} line(s) for restaurant {} - itemsTotal={} problems={}",
                validated.size(), restaurantId, itemsTotal, problems.size());

        return new MenuValidationResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.isOpen(),
                restaurant.getDeliveryFee(),
                restaurant.getMinOrderAmount(),
                restaurant.getPreparationMinutes(),
                itemsTotal,
                validated,
                problems);
    }
}
