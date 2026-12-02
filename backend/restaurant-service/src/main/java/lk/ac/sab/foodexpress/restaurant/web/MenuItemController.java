package lk.ac.sab.foodexpress.restaurant.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemRequest;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemResponse;
import lk.ac.sab.foodexpress.restaurant.service.RestaurantService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * A menu item is addressable in its own right, so it gets its own resource path.
 * Creating one happens under its parent restaurant
 * (POST /api/restaurants/{id}/menu) because a dish cannot exist without a menu.
 *
 *   GET    /api/menu-items/{id}              read
 *   PUT    /api/menu-items/{id}              full update
 *   PATCH  /api/menu-items/{id}/availability mark sold out or back in stock
 *   DELETE /api/menu-items/{id}              remove
 */
@RestController
@RequestMapping("/api/menu-items")
public class MenuItemController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String XML = MediaType.APPLICATION_XML_VALUE;

    private final RestaurantService restaurantService;

    public MenuItemController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping(value = "/{id}", produces = {JSON, XML})
    public MenuItemResponse getOne(@PathVariable Long id) {
        return restaurantService.findMenuItem(id);
    }

    @PutMapping(value = "/{id}", consumes = JSON, produces = JSON)
    public MenuItemResponse update(@PathVariable Long id,
                                   @Valid @RequestBody MenuItemRequest request,
                                   CallerContext caller) {
        return restaurantService.updateMenuItem(id, request, caller);
    }

    @PatchMapping(value = "/{id}/availability", consumes = JSON, produces = JSON)
    public MenuItemResponse setAvailability(@PathVariable Long id,
                                            @RequestBody Map<String, Boolean> body,
                                            CallerContext caller) {
        Boolean available = body.get("available");
        if (available == null) {
            throw new IllegalArgumentException("Body must contain a boolean field named 'available'");
        }
        return restaurantService.setItemAvailability(id, available, caller);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, CallerContext caller) {
        restaurantService.deleteMenuItem(id, caller);
        return ResponseEntity.noContent().build();
    }
}
