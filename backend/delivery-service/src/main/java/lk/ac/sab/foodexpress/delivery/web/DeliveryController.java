package lk.ac.sab.foodexpress.delivery.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.delivery.dto.AssignRiderRequest;
import lk.ac.sab.foodexpress.delivery.dto.CreateDeliveryRequest;
import lk.ac.sab.foodexpress.delivery.dto.DeliveryResponse;
import lk.ac.sab.foodexpress.delivery.dto.DeliveryStatusChangeRequest;
import lk.ac.sab.foodexpress.delivery.service.DeliveryService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Delivery resources.
 *
 *   POST   /api/deliveries                    create a job (called by order-service)
 *   GET    /api/deliveries/available          the open job board, for riders
 *   GET    /api/deliveries/mine               the jobs of the signed-in rider
 *   POST   /api/deliveries/{id}/accept        claim a job
 *   PATCH  /api/deliveries/{id}/status        picked up / delivered / cancelled
 *   GET    /api/deliveries/{id}               one job
 *   GET    /api/deliveries/order/{reference}  track the delivery of an order
 *   GET    /api/deliveries                    every job (admin)
 */
@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    /**
     * Service-to-service: order-service posts here directly, not through the
     * gateway, so the request carries no JWT and this method takes no CallerContext.
     */
    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<DeliveryResponse> create(@Valid @RequestBody CreateDeliveryRequest request) {
        DeliveryResponse created = deliveryService.create(request);
        return ResponseEntity.created(URI.create("/api/deliveries/" + created.id())).body(created);
    }

    @GetMapping(value = "/available", produces = JSON)
    public List<DeliveryResponse> available(CallerContext caller) {
        return deliveryService.availableJobs(caller);
    }

    @GetMapping(value = "/mine", produces = JSON)
    public List<DeliveryResponse> mine(CallerContext caller) {
        return deliveryService.myJobs(caller);
    }

    @PostMapping(value = "/{id}/accept", produces = JSON)
    public DeliveryResponse accept(@PathVariable Long id, CallerContext caller) {
        return deliveryService.accept(id, caller);
    }

    @PostMapping(value = "/{id}/assign", consumes = JSON, produces = JSON)
    public DeliveryResponse assign(@PathVariable Long id,
                                   @Valid @RequestBody AssignRiderRequest request,
                                   CallerContext caller) {
        return deliveryService.assign(id, request.riderId(), caller);
    }

    @GetMapping(value = "/restaurant/{restaurantId}", produces = JSON)
    public List<DeliveryResponse> forRestaurant(@PathVariable Long restaurantId, CallerContext caller) {
        return deliveryService.forRestaurant(restaurantId, caller);
    }

    @PatchMapping(value = "/{id}/status", consumes = JSON, produces = JSON)
    public DeliveryResponse changeStatus(@PathVariable Long id,
                                         @Valid @RequestBody DeliveryStatusChangeRequest request,
                                         CallerContext caller) {
        return deliveryService.changeStatus(id, request, caller);
    }

    @GetMapping(value = "/order/{reference}", produces = JSON)
    public DeliveryResponse byOrderReference(@PathVariable String reference, CallerContext caller) {
        return deliveryService.findByOrderReference(reference, caller);
    }

    @GetMapping(value = "/{id}", produces = JSON)
    public DeliveryResponse getOne(@PathVariable Long id, CallerContext caller) {
        return deliveryService.findById(id, caller);
    }

    @GetMapping(produces = JSON)
    public List<DeliveryResponse> all(CallerContext caller) {
        return deliveryService.findAll(caller);
    }
}
