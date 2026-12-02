package lk.ac.sab.foodexpress.restaurant.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.restaurant.domain.MenuItem;
import lk.ac.sab.foodexpress.restaurant.domain.MenuItemRepository;
import lk.ac.sab.foodexpress.restaurant.domain.Restaurant;
import lk.ac.sab.foodexpress.restaurant.domain.RestaurantRepository;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemRequest;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemResponse;
import lk.ac.sab.foodexpress.restaurant.dto.MenuResponse;
import lk.ac.sab.foodexpress.restaurant.dto.RatingUpdateRequest;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantListResponse;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantRequest;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** Restaurant and menu use cases. */
@Service
public class RestaurantService {

    private final RestaurantRepository restaurants;
    private final MenuItemRepository menuItems;

    public RestaurantService(RestaurantRepository restaurants, MenuItemRepository menuItems) {
        this.restaurants = restaurants;
        this.menuItems = menuItems;
    }

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public RestaurantListResponse search(String city, String cuisine, String search, boolean openOnly) {
        List<RestaurantResponse> found = restaurants
                .search(blankToNull(city), blankToNull(cuisine), blankToNull(search), openOnly)
                .stream()
                .map(RestaurantResponse::from)
                .toList();
        return RestaurantListResponse.of(found);
    }

    @Transactional(readOnly = true)
    public RestaurantResponse findById(Long id) {
        return RestaurantResponse.from(require(id));
    }

    @Transactional(readOnly = true)
    public RestaurantListResponse findByOwner(Long ownerId) {
        return RestaurantListResponse.of(
                restaurants.findByOwnerId(ownerId).stream().map(RestaurantResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public List<String> cuisines() {
        return restaurants.findDistinctCuisines();
    }

    @Transactional(readOnly = true)
    public MenuResponse menu(Long restaurantId) {
        Restaurant restaurant = require(restaurantId);
        List<MenuItemResponse> items = menuItems
                .findByRestaurantIdOrderByCategoryAscNameAsc(restaurantId)
                .stream()
                .map(MenuItemResponse::from)
                .toList();
        return new MenuResponse(restaurant.getId(), restaurant.getName(), restaurant.isOpen(), items.size(), items);
    }

    @Transactional(readOnly = true)
    public MenuItemResponse findMenuItem(Long itemId) {
        return MenuItemResponse.from(requireItem(itemId));
    }

    // ----------------------------------------------------------------- writes

    @Transactional
    public RestaurantResponse create(RestaurantRequest request, CallerContext caller) {
        caller.requireRole(UserRole.RESTAURANT_OWNER, UserRole.ADMIN);

        Restaurant restaurant = new Restaurant(
                caller.userId(), request.name().trim(), request.description(), request.cuisine().trim(),
                request.addressLine(), request.city().trim(), request.phone(), request.imageUrl());
        applyTerms(restaurant, request);

        return RestaurantResponse.from(restaurants.save(restaurant));
    }

    @Transactional
    public RestaurantResponse update(Long id, RestaurantRequest request, CallerContext caller) {
        Restaurant restaurant = requireOwned(id, caller);
        restaurant.setName(request.name().trim());
        restaurant.setDescription(request.description());
        restaurant.setCuisine(request.cuisine().trim());
        restaurant.setAddressLine(request.addressLine());
        restaurant.setCity(request.city().trim());
        restaurant.setPhone(request.phone());
        restaurant.setImageUrl(request.imageUrl());
        applyTerms(restaurant, request);
        return RestaurantResponse.from(restaurants.save(restaurant));
    }

    @Transactional
    public RestaurantResponse setOpen(Long id, boolean open, CallerContext caller) {
        Restaurant restaurant = requireOwned(id, caller);
        restaurant.setOpen(open);
        return RestaurantResponse.from(restaurants.save(restaurant));
    }

    @Transactional
    public MenuItemResponse addMenuItem(Long restaurantId, MenuItemRequest request, CallerContext caller) {
        Restaurant restaurant = requireOwned(restaurantId, caller);

        MenuItem item = new MenuItem(request.name().trim(), request.description(),
                request.category().trim(), request.price(), request.imageUrl(), request.vegetarian());
        restaurant.addMenuItem(item);

        restaurants.save(restaurant);
        return MenuItemResponse.from(item);
    }

    @Transactional
    public MenuItemResponse updateMenuItem(Long itemId, MenuItemRequest request, CallerContext caller) {
        MenuItem item = requireItem(itemId);
        requireOwned(item.getRestaurant().getId(), caller);

        item.setName(request.name().trim());
        item.setDescription(request.description());
        item.setCategory(request.category().trim());
        item.setPrice(request.price());
        item.setImageUrl(request.imageUrl());
        item.setVegetarian(request.vegetarian());
        return MenuItemResponse.from(menuItems.save(item));
    }

    @Transactional
    public MenuItemResponse setItemAvailability(Long itemId, boolean available, CallerContext caller) {
        MenuItem item = requireItem(itemId);
        requireOwned(item.getRestaurant().getId(), caller);
        item.setAvailable(available);
        return MenuItemResponse.from(menuItems.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long itemId, CallerContext caller) {
        MenuItem item = requireItem(itemId);
        requireOwned(item.getRestaurant().getId(), caller);
        menuItems.delete(item);
    }

    /** Called by review-service once a new review has been stored. */
    @Transactional
    public RestaurantResponse updateRating(Long id, RatingUpdateRequest request) {
        Restaurant restaurant = require(id);
        restaurant.applyRating(request.average(), request.count());
        return RestaurantResponse.from(restaurants.save(restaurant));
    }

    // -------------------------------------------------------------- internals

    private void applyTerms(Restaurant restaurant, RestaurantRequest request) {
        restaurant.setDeliveryFee(request.deliveryFee());
        restaurant.setMinOrderAmount(request.minOrderAmount());
        restaurant.setPreparationMinutes(request.preparationMinutes());
    }

    private Restaurant require(Long id) {
        return restaurants.findById(id).orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }

    private MenuItem requireItem(Long id) {
        return menuItems.findById(id).orElseThrow(() -> new ResourceNotFoundException("Menu item", id));
    }

    /** A restaurant may only be modified by the owner who created it, or by an admin. */
    private Restaurant requireOwned(Long restaurantId, CallerContext caller) {
        Restaurant restaurant = require(restaurantId);
        if (!caller.isAdmin() && !restaurant.getOwnerId().equals(caller.userId())) {
            throw new AccessDeniedException("You do not own restaurant " + restaurantId);
        }
        return restaurant;
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
