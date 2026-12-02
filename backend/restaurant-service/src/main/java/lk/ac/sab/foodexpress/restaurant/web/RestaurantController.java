package lk.ac.sab.foodexpress.restaurant.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemRequest;
import lk.ac.sab.foodexpress.restaurant.dto.MenuItemResponse;
import lk.ac.sab.foodexpress.restaurant.dto.MenuResponse;
import lk.ac.sab.foodexpress.restaurant.dto.MenuValidationRequest;
import lk.ac.sab.foodexpress.restaurant.dto.MenuValidationResponse;
import lk.ac.sab.foodexpress.restaurant.dto.RatingUpdateRequest;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantListResponse;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantRequest;
import lk.ac.sab.foodexpress.restaurant.dto.RestaurantResponse;
import lk.ac.sab.foodexpress.restaurant.service.MenuValidationService;
import lk.ac.sab.foodexpress.restaurant.service.RestaurantService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Restaurant resources.
 *
 * Every read method declares
 *     produces = { application/json, application/xml }
 * so the SAME endpoint returns either format. The caller picks with the HTTP Accept
 * header, which is standard HTTP content negotiation:
 *
 *     curl http://localhost:8080/api/restaurants -H "Accept: application/json"
 *     curl http://localhost:8080/api/restaurants -H "Accept: application/xml"
 *
 * When no Accept header is sent, JSON is returned because it is listed first.
 */
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String XML = MediaType.APPLICATION_XML_VALUE;

    private final RestaurantService restaurantService;
    private final MenuValidationService menuValidationService;

    public RestaurantController(RestaurantService restaurantService,
                                MenuValidationService menuValidationService) {
        this.restaurantService = restaurantService;
        this.menuValidationService = menuValidationService;
    }

    // ------------------------------------------------------------------ reads

    /** Search. All four query parameters are optional and combine with AND. */
    @GetMapping(produces = {JSON, XML})
    public RestaurantListResponse search(@RequestParam(required = false) String city,
                                         @RequestParam(required = false) String cuisine,
                                         @RequestParam(required = false) String search,
                                         @RequestParam(defaultValue = "false") boolean openOnly) {
        return restaurantService.search(city, cuisine, search, openOnly);
    }

    /** The restaurants belonging to the signed-in owner, for the owner dashboard. */
    @GetMapping(value = "/mine", produces = {JSON, XML})
    public RestaurantListResponse mine(CallerContext caller) {
        return restaurantService.findByOwner(caller.userId());
    }

    @GetMapping(value = "/{id}", produces = {JSON, XML})
    public RestaurantResponse getOne(@PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @GetMapping(value = "/{id}/menu", produces = {JSON, XML})
    public MenuResponse menu(@PathVariable Long id) {
        return restaurantService.menu(id);
    }

    // ----------------------------------------------------------------- writes

    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody RestaurantRequest request,
                                                     CallerContext caller) {
        RestaurantResponse created = restaurantService.create(request, caller);
        return ResponseEntity.created(URI.create("/api/restaurants/" + created.id())).body(created);
    }

    @PutMapping(value = "/{id}", consumes = JSON, produces = JSON)
    public RestaurantResponse update(@PathVariable Long id,
                                     @Valid @RequestBody RestaurantRequest request,
                                     CallerContext caller) {
        return restaurantService.update(id, request, caller);
    }

    /** PATCH because only the open/closed flag changes. */
    @PatchMapping(value = "/{id}/status", consumes = JSON, produces = JSON)
    public RestaurantResponse setStatus(@PathVariable Long id,
                                        @RequestBody Map<String, Boolean> body,
                                        CallerContext caller) {
        Boolean open = body.get("open");
        if (open == null) {
            throw new IllegalArgumentException("Body must contain a boolean field named 'open'");
        }
        return restaurantService.setOpen(id, open, caller);
    }

    @PostMapping(value = "/{id}/menu", consumes = JSON, produces = JSON)
    public ResponseEntity<MenuItemResponse> addMenuItem(@PathVariable Long id,
                                                        @Valid @RequestBody MenuItemRequest request,
                                                        CallerContext caller) {
        MenuItemResponse created = restaurantService.addMenuItem(id, request, caller);
        return ResponseEntity.created(URI.create("/api/menu-items/" + created.id())).body(created);
    }

    // ------------------------------------------------- service-to-service APIs

    /**
     * Called by ORDER-SERVICE during checkout. See {@link MenuValidationService}.
     *
     * This endpoint is the reason order-service can never be tricked by a tampered
     * price in the browser: it recalculates every line from the restaurant database.
     */
    @PostMapping(value = "/{id}/menu/validate", consumes = JSON, produces = JSON)
    public MenuValidationResponse validateMenu(@PathVariable Long id,
                                               @Valid @RequestBody MenuValidationRequest request) {
        return menuValidationService.validate(id, request);
    }

    /** Called by REVIEW-SERVICE whenever the average rating of a restaurant changes. */
    @PutMapping(value = "/{id}/rating", consumes = JSON, produces = JSON)
    public RestaurantResponse updateRating(@PathVariable Long id,
                                           @Valid @RequestBody RatingUpdateRequest request) {
        return restaurantService.updateRating(id, request);
    }

    /** Distinct cuisine values, used to build the filter dropdown in the client. */
    @GetMapping(value = "/cuisines", produces = {JSON, XML})
    public List<String> cuisines() {
        return restaurantService.cuisines();
    }

    @DeleteMapping("/{id}/menu/{itemId}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable Long id,
                                               @PathVariable Long itemId,
                                               CallerContext caller) {
        restaurantService.deleteMenuItem(itemId, caller);
        return ResponseEntity.noContent().build();
    }
}
