package lk.ac.sab.foodexpress.order.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.BusinessRuleException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.order.client.DeliveryClient;
import lk.ac.sab.foodexpress.order.client.NotificationClient;
import lk.ac.sab.foodexpress.order.client.RestaurantClient;
import lk.ac.sab.foodexpress.order.client.UserClient;
import lk.ac.sab.foodexpress.order.domain.CustomerOrder;
import lk.ac.sab.foodexpress.order.domain.CustomerOrderRepository;
import lk.ac.sab.foodexpress.order.domain.OrderItem;
import lk.ac.sab.foodexpress.order.domain.OrderStatus;
import lk.ac.sab.foodexpress.order.dto.CancelOrderRequest;
import lk.ac.sab.foodexpress.order.dto.OrderResponse;
import lk.ac.sab.foodexpress.order.dto.OrderSummaryResponse;
import lk.ac.sab.foodexpress.order.dto.PlaceOrderRequest;
import lk.ac.sab.foodexpress.order.dto.StatusChangeRequest;
import lk.ac.sab.foodexpress.order.soap.PaymentSoapClient;
import lk.ac.sab.foodexpress.order.soap.PaymentSoapFaultException;
import lk.ac.sab.foodexpress.order.soap.SoapTrace;
import lk.ac.sab.foodexpress.order.soap.SoapTraceSanitizer;
import lk.ac.sab.foodexpress.payments.contract.PaymentMethod;
import lk.ac.sab.foodexpress.payments.contract.PaymentStatus;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentResponse;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Everything that happens to an order.
 *
 * {@link #placeOrder} is the method to walk through during the demonstration: one
 * REST request from the browser fans out into a REST call, a SOAP call and two more
 * REST calls, and the result of each one is visible in the order that comes back.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final DateTimeFormatter REFERENCE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String CURRENCY = "LKR";

    private final CustomerOrderRepository orders;
    private final RestaurantClient restaurantClient;
    private final PaymentSoapClient paymentSoapClient;
    private final DeliveryClient deliveryClient;
    private final NotificationClient notificationClient;
    private final UserClient userClient;
    private final SoapTraceSanitizer soapTraceSanitizer;
    private final BigDecimal serviceChargeRate;

    public OrderService(CustomerOrderRepository orders,
                        RestaurantClient restaurantClient,
                        PaymentSoapClient paymentSoapClient,
                        DeliveryClient deliveryClient,
                        NotificationClient notificationClient,
                        UserClient userClient,
                        SoapTraceSanitizer soapTraceSanitizer,
                        @Value("${foodexpress.order.service-charge-rate:0.02}") BigDecimal serviceChargeRate) {
        this.orders = orders;
        this.restaurantClient = restaurantClient;
        this.paymentSoapClient = paymentSoapClient;
        this.deliveryClient = deliveryClient;
        this.notificationClient = notificationClient;
        this.userClient = userClient;
        this.soapTraceSanitizer = soapTraceSanitizer;
        this.serviceChargeRate = serviceChargeRate;
    }

    // ======================================================== place an order

    /**
     * The checkout.
     *
     * Step 1  REST  -> restaurant-service  price the basket from the real menu
     * Step 2  local                        build and persist the order
     * Step 3  SOAP  -> payment-service     authorise the payment
     * Step 4  REST  -> delivery-service    create the delivery job
     * Step 5  REST  -> notification-service tell the customer
     *
     * Steps 1 and 3 are mandatory: if either refuses, no confirmed order exists.
     * Steps 4 and 5 are best effort, because the customer has already paid by then.
     */
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request, CallerContext caller) {
        caller.requireRole(UserRole.CUSTOMER, UserRole.ADMIN);
        validateCardDetails(request);

        // --- step 1: ask restaurant-service what this basket really costs -----
        List<RestaurantClient.ValidationLine> lines = request.items().stream()
                .map(item -> new RestaurantClient.ValidationLine(item.menuItemId(), item.quantity()))
                .toList();

        RestaurantClient.ValidationResponse validation =
                restaurantClient.validateBasket(request.restaurantId(), lines);

        if (!validation.problems().isEmpty()) {
            throw new BusinessRuleException(String.join(" ", validation.problems()));
        }

        // --- step 2: build the order from the validated prices ----------------
        Optional<UserClient.UserSummary> profile = userClient.findSummary(caller.userId());
        String customerName = profile.map(UserClient.UserSummary::fullName).orElse(caller.email());
        String customerPhone = profile.map(UserClient.UserSummary::phone).orElse(null);

        CustomerOrder order = new CustomerOrder(
                nextOrderReference(),
                caller.userId(),
                customerName,
                caller.email(),
                customerPhone,
                validation.restaurantId(),
                validation.restaurantName(),
                request.deliveryAddress().trim(),
                request.deliveryNote());

        for (RestaurantClient.ValidatedLine line : validation.lines()) {
            order.addItem(new OrderItem(line.menuItemId(), line.name(),
                    line.unitPrice(), line.quantity(), line.lineTotal()));
        }

        BigDecimal serviceCharge = validation.itemsTotal()
                .multiply(serviceChargeRate)
                .setScale(2, RoundingMode.HALF_UP);

        order.applyTotals(validation.itemsTotal(), validation.deliveryFee(), serviceCharge);
        order.setEstimatedMinutes(validation.preparationMinutes() + 20);
        orders.save(order);

        // --- step 3: authorise the payment over SOAP --------------------------
        settlePayment(order, request);

        // --- steps 4 and 5: only once the order is actually confirmed ---------
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            createDeliveryJob(order, validation);
            notifyCustomer(order, "Order confirmed",
                    "Your order " + order.getOrderReference() + " from " + order.getRestaurantName()
                            + " is confirmed. Estimated delivery in " + order.getEstimatedMinutes() + " minutes.");
        } else {
            notifyCustomer(order, "Payment failed",
                    "We could not take payment for order " + order.getOrderReference()
                            + ". " + order.getPaymentMessage());
        }

        orders.save(order);
        return OrderResponse.from(order);
    }

    /**
     * Calls the SOAP payment service and records the outcome on the order.
     *
     * A declined card does not throw. The order is kept with status PAYMENT_FAILED
     * so the customer can see what happened and the attempt is not silently lost;
     * throwing here would roll the transaction back and erase it.
     */
    private void settlePayment(CustomerOrder order, PlaceOrderRequest request) {
        ProcessPaymentRequest soapRequest = buildPaymentRequest(order, request);

        try {
            PaymentSoapClient.Call<ProcessPaymentResponse> call = paymentSoapClient.processPayment(soapRequest);
            ProcessPaymentResponse response = call.response();

            // The card number never reaches the database, only the masked form.
            order.applySoapTrace(soapTraceSanitizer.sanitize(call.trace().requestXml()),
                    soapTraceSanitizer.sanitize(call.trace().responseXml()));
            order.applyPayment(
                    response.getMethod().name(),
                    response.getStatus().name(),
                    response.getTransactionId(),
                    response.getMessage());

            boolean settled = response.getStatus() == PaymentStatus.AUTHORIZED
                    || response.getStatus() == PaymentStatus.PENDING;

            order.changeStatus(settled ? OrderStatus.CONFIRMED : OrderStatus.PAYMENT_FAILED);
            log.info("Order {} payment {} -> order status {}",
                    order.getOrderReference(), response.getStatus(), order.getStatus());

        } catch (PaymentSoapFaultException ex) {
            // The payment service rejected the message itself. Keep the evidence.
            SoapTrace trace = ex.getTrace();
            order.applySoapTrace(soapTraceSanitizer.sanitize(trace.requestXml()),
                    soapTraceSanitizer.sanitize(trace.responseXml()));
            order.applyPayment(request.paymentMethod().name(), "FAULT", null,
                    "The payment service rejected the request: " + ex.getMessage());
            order.changeStatus(OrderStatus.PAYMENT_FAILED);
            log.warn("Order {} failed with a SOAP fault: {}", order.getOrderReference(), ex.getMessage());
        }
    }

    private ProcessPaymentRequest buildPaymentRequest(CustomerOrder order, PlaceOrderRequest request) {
        ProcessPaymentRequest soapRequest = new ProcessPaymentRequest();
        soapRequest.setOrderReference(order.getOrderReference());
        soapRequest.setCustomerId(order.getCustomerId());
        soapRequest.setAmount(order.getTotalAmount());
        soapRequest.setCurrency(CURRENCY);
        soapRequest.setMethod(request.paymentMethod());

        if (request.paymentMethod() == PaymentMethod.CARD) {
            soapRequest.setCardHolderName(request.cardHolderName());
            soapRequest.setCardNumber(request.cardNumber());
            soapRequest.setExpiryMonth(request.expiryMonth());
            soapRequest.setExpiryYear(request.expiryYear());
            soapRequest.setCvv(request.cvv());
        }
        return soapRequest;
    }

    private void createDeliveryJob(CustomerOrder order, RestaurantClient.ValidationResponse validation) {
        deliveryClient.createDelivery(new DeliveryClient.CreateDeliveryRequest(
                order.getOrderReference(),
                order.getId(),
                order.getCustomerId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getRestaurantId(),
                order.getRestaurantName(),
                validation.restaurantName(),
                order.getDeliveryAddress(),
                order.getEstimatedMinutes()));
    }

    private void notifyCustomer(CustomerOrder order, String subject, String message) {
        notificationClient.send(new NotificationClient.NotificationRequest(
                order.getCustomerId(),
                order.getCustomerEmail(),
                "EMAIL",
                subject,
                message,
                order.getOrderReference()));
    }

    // ================================================================= reads

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id, CallerContext caller) {
        CustomerOrder order = require(id);
        requireVisibleTo(order, caller);
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse findByReference(String reference, CallerContext caller) {
        CustomerOrder order = orders.findByOrderReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("No order found with reference " + reference));
        requireVisibleTo(order, caller);
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findMine(CallerContext caller) {
        return orders.findByCustomerIdOrderByIdDesc(caller.userId()).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findForRestaurant(Long restaurantId, CallerContext caller) {
        caller.requireRole(UserRole.RESTAURANT_OWNER, UserRole.ADMIN);
        return orders.findByRestaurantIdOrderByIdDesc(restaurantId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll(CallerContext caller) {
        caller.requireRole(UserRole.ADMIN);
        return orders.findAllByOrderByIdDesc().stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * Service-to-service lookup used by review-service to verify that a reviewer
     * actually received the order they are writing about.
     */
    @Transactional(readOnly = true)
    public OrderSummaryResponse internalSummary(String orderReference) {
        return orders.findByOrderReference(orderReference)
                .map(OrderSummaryResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No order found with reference " + orderReference));
    }

    @Transactional(readOnly = true)
    public CustomerOrder requireForTrace(Long id, CallerContext caller) {
        CustomerOrder order = require(id);
        requireVisibleTo(order, caller);
        return order;
    }

    // ============================================================== lifecycle

    /** Used by the restaurant dashboard and by administrators. */
    @Transactional
    public OrderResponse changeStatus(Long id, StatusChangeRequest request, CallerContext caller) {
        CustomerOrder order = require(id);
        OrderStatus target = request.status();

        requireStatusChangeAllowed(caller, target);

        if (!order.getStatus().canMoveTo(target)) {
            throw new BusinessRuleException("An order that is " + order.getStatus()
                    + " cannot move to " + target + ". Allowed next: " + order.getStatus().allowedNext());
        }

        order.changeStatus(target);
        orders.save(order);

        notifyCustomer(order, "Order update",
                "Order " + order.getOrderReference() + " is now " + target.name().replace('_', ' ').toLowerCase());

        return OrderResponse.from(order);
    }

    /**
     * Called by delivery-service, not by a browser, when a rider collects or
     * delivers an order. It keeps the order status in step with the delivery status
     * without the client having to update two services itself.
     */
    @Transactional
    public OrderResponse applyInternalStatus(String orderReference, OrderStatus target) {
        CustomerOrder order = orders.findByOrderReference(orderReference)
                .orElseThrow(() -> new ResourceNotFoundException("No order found with reference " + orderReference));

        if (order.getStatus() == target) {
            return OrderResponse.from(order);
        }
        if (!order.getStatus().canMoveTo(target)) {
            throw new BusinessRuleException("An order that is " + order.getStatus()
                    + " cannot move to " + target);
        }

        order.changeStatus(target);
        orders.save(order);
        log.info("delivery-service moved order {} to {}", orderReference, target);

        notifyCustomer(order, "Order update",
                "Order " + order.getOrderReference() + " is now " + target.name().replace('_', ' ').toLowerCase());

        return OrderResponse.from(order);
    }

    /**
     * Cancels an order and, when money was actually taken, refunds it through the
     * SOAP service. This is the second SOAP operation the demonstration can show.
     */
    @Transactional
    public OrderResponse cancel(Long id, CancelOrderRequest request, CallerContext caller) {
        CustomerOrder order = require(id);

        boolean ownCancellation = order.getCustomerId().equals(caller.userId());
        if (!ownCancellation && !caller.hasRole(UserRole.ADMIN, UserRole.RESTAURANT_OWNER)) {
            throw new AccessDeniedException("You may only cancel your own orders");
        }

        if (order.getStatus().isTerminal()) {
            throw new BusinessRuleException("Order " + order.getOrderReference()
                    + " is already " + order.getStatus() + " and cannot be cancelled");
        }
        if (!order.getStatus().canMoveTo(OrderStatus.CANCELLED)) {
            throw new BusinessRuleException("An order that is " + order.getStatus() + " can no longer be cancelled");
        }

        refundIfPaid(order, request.reason());

        order.cancel(request.reason());
        orders.save(order);

        notifyCustomer(order, "Order cancelled",
                "Order " + order.getOrderReference() + " was cancelled. Reason: " + request.reason());

        return OrderResponse.from(order);
    }

    private void refundIfPaid(CustomerOrder order, String reason) {
        boolean moneyWasTaken = PaymentStatus.AUTHORIZED.name().equals(order.getPaymentStatus())
                && StringUtils.hasText(order.getPaymentTransactionId());

        if (!moneyWasTaken) {
            return;
        }

        RefundPaymentRequest refundRequest = new RefundPaymentRequest();
        refundRequest.setTransactionId(order.getPaymentTransactionId());
        refundRequest.setReason(reason);

        try {
            var call = paymentSoapClient.refundPayment(refundRequest);
            order.applyPayment(order.getPaymentMethod(),
                    call.response().getStatus().name(),
                    order.getPaymentTransactionId(),
                    call.response().getMessage());
            log.info("Refunded order {} transaction {}", order.getOrderReference(), order.getPaymentTransactionId());

        } catch (PaymentSoapFaultException ex) {
            // Do not block the cancellation: record it and let an administrator follow up.
            log.warn("Refund of order {} was refused: {}", order.getOrderReference(), ex.getMessage());
            order.applyPayment(order.getPaymentMethod(), order.getPaymentStatus(),
                    order.getPaymentTransactionId(),
                    "Cancelled, but the refund was refused: " + ex.getMessage());
        }
    }

    // ================================================================ helpers

    private void validateCardDetails(PlaceOrderRequest request) {
        if (request.paymentMethod() != PaymentMethod.CARD) {
            return;
        }
        if (!StringUtils.hasText(request.cardHolderName())) {
            throw new IllegalArgumentException("Card payments require the name on the card");
        }
        if (!StringUtils.hasText(request.cardNumber())) {
            throw new IllegalArgumentException("Card payments require a card number");
        }
        if (request.expiryMonth() == null || request.expiryYear() == null) {
            throw new IllegalArgumentException("Card payments require an expiry month and year");
        }
        if (!StringUtils.hasText(request.cvv())) {
            throw new IllegalArgumentException("Card payments require the security code");
        }
    }

    private void requireStatusChangeAllowed(CallerContext caller, OrderStatus target) {
        if (caller.isAdmin()) {
            return;
        }
        boolean allowed = switch (target) {
            case PREPARING, READY_FOR_PICKUP, CANCELLED -> caller.hasRole(UserRole.RESTAURANT_OWNER);
            case OUT_FOR_DELIVERY, DELIVERED -> caller.hasRole(UserRole.RIDER);
            default -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("Role " + caller.role() + " may not move an order to " + target);
        }
    }

    /** A customer sees only their own orders; staff roles and admins see all. */
    private void requireVisibleTo(CustomerOrder order, CallerContext caller) {
        if (caller.hasRole(UserRole.ADMIN, UserRole.RESTAURANT_OWNER, UserRole.RIDER)) {
            return;
        }
        if (!order.getCustomerId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only view your own orders");
        }
    }

    private CustomerOrder require(Long id) {
        return orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    /** Produces references such as FX-20261201-0007. */
    private String nextOrderReference() {
        String prefix = "FX-" + LocalDate.now().format(REFERENCE_DATE) + "-";
        long todaySoFar = orders.countByOrderReferenceStartingWith(prefix);

        for (int attempt = 1; attempt <= 50; attempt++) {
            String candidate = prefix + String.format("%04d", todaySoFar + attempt);
            if (orders.findByOrderReference(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new BusinessRuleException("Could not allocate an order reference, please try again");
    }
}
