package lk.ac.sab.foodexpress.order.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.order.domain.OrderStatus;
import lk.ac.sab.foodexpress.order.dto.CancelOrderRequest;
import lk.ac.sab.foodexpress.order.dto.OrderResponse;
import lk.ac.sab.foodexpress.order.dto.OrderSummaryResponse;
import lk.ac.sab.foodexpress.order.dto.PlaceOrderRequest;
import lk.ac.sab.foodexpress.order.dto.StatusChangeRequest;
import lk.ac.sab.foodexpress.order.service.OrderService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
 * Order resources.
 *
 *   POST   /api/orders                      place an order (the checkout)
 *   GET    /api/orders/mine                 the signed-in customer's orders
 *   GET    /api/orders/{id}                 one order
 *   GET    /api/orders/reference/{ref}      the same order by its printed reference
 *   GET    /api/orders?restaurantId=1       the queue of one restaurant
 *   GET    /api/orders                      every order (admin)
 *   PATCH  /api/orders/{id}/status          move it along the life cycle
 *   POST   /api/orders/{id}/cancel          cancel, refunding over SOAP if paid
 *
 * A note on POST /api/orders: it answers 201 Created even when the card was
 * declined. The order resource really was created, and its body carries
 * status = PAYMENT_FAILED together with the message from the payment service.
 * Keeping the failed attempt is deliberate - it is what lets the customer see why
 * the payment did not go through, and it keeps the SOAP trace for inspection.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody PlaceOrderRequest request,
                                                    CallerContext caller) {
        OrderResponse order = orderService.placeOrder(request, caller);
        return ResponseEntity
                .created(URI.create("/api/orders/" + order.id()))
                .body(order);
    }

    @GetMapping(value = "/mine", produces = JSON)
    public List<OrderResponse> myOrders(CallerContext caller) {
        return orderService.findMine(caller);
    }

    @GetMapping(produces = JSON)
    public List<OrderResponse> list(@RequestParam(required = false) Long restaurantId, CallerContext caller) {
        return restaurantId == null
                ? orderService.findAll(caller)
                : orderService.findForRestaurant(restaurantId, caller);
    }

    @GetMapping(value = "/{id}", produces = JSON)
    public OrderResponse getOne(@PathVariable Long id, CallerContext caller) {
        return orderService.findById(id, caller);
    }

    @GetMapping(value = "/reference/{reference}", produces = JSON)
    public OrderResponse getByReference(@PathVariable String reference, CallerContext caller) {
        return orderService.findByReference(reference, caller);
    }

    @PatchMapping(value = "/{id}/status", consumes = JSON, produces = JSON)
    public OrderResponse changeStatus(@PathVariable Long id,
                                      @Valid @RequestBody StatusChangeRequest request,
                                      CallerContext caller) {
        return orderService.changeStatus(id, request, caller);
    }

    @PostMapping(value = "/{id}/cancel", consumes = JSON, produces = JSON)
    public OrderResponse cancel(@PathVariable Long id,
                                @Valid @RequestBody CancelOrderRequest request,
                                CallerContext caller) {
        return orderService.cancel(id, request, caller);
    }

    /**
     * Service-to-service only: review-service checks here that the reviewer really
     * received the order before it accepts a rating for a restaurant.
     */
    @GetMapping(value = "/internal/{reference}/summary", produces = JSON)
    public OrderSummaryResponse internalSummary(@PathVariable String reference) {
        return orderService.internalSummary(reference);
    }

    /**
     * Service-to-service only: delivery-service calls this when a rider picks an
     * order up or hands it over, so the order status follows the delivery status.
     *
     * It takes no CallerContext because the call does not come from a browser and
     * therefore carries no JWT. The gateway never routes a request here, since the
     * path is only reachable on the internal service address.
     */
    @PutMapping(value = "/internal/{reference}/status", consumes = JSON, produces = JSON)
    public OrderResponse applyInternalStatus(@PathVariable String reference,
                                             @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) {
            throw new IllegalArgumentException("Body must contain a field named 'status'");
        }
        return orderService.applyInternalStatus(reference, OrderStatus.valueOf(status));
    }
}
