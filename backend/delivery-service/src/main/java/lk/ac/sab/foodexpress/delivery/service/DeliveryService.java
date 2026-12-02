package lk.ac.sab.foodexpress.delivery.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.BusinessRuleException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.delivery.client.OrderStatusClient;
import lk.ac.sab.foodexpress.delivery.client.RiderDirectoryClient;
import lk.ac.sab.foodexpress.delivery.domain.Delivery;
import lk.ac.sab.foodexpress.delivery.domain.DeliveryRepository;
import lk.ac.sab.foodexpress.delivery.domain.DeliveryStatus;
import lk.ac.sab.foodexpress.delivery.dto.CreateDeliveryRequest;
import lk.ac.sab.foodexpress.delivery.dto.DeliveryResponse;
import lk.ac.sab.foodexpress.delivery.dto.DeliveryStatusChangeRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Delivery job creation, rider assignment and status tracking. */
@Service
public class DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    /** Delivery states that still occupy a rider. */
    private static final List<DeliveryStatus> ACTIVE_FOR_RIDER =
            List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP);

    private final DeliveryRepository deliveries;
    private final OrderStatusClient orderStatusClient;
    private final RiderDirectoryClient riderDirectoryClient;
    private final int maxActiveJobsPerRider;

    public DeliveryService(DeliveryRepository deliveries,
                           OrderStatusClient orderStatusClient,
                           RiderDirectoryClient riderDirectoryClient,
                           @Value("${foodexpress.delivery.max-active-jobs-per-rider:3}") int maxActiveJobsPerRider) {
        this.deliveries = deliveries;
        this.orderStatusClient = orderStatusClient;
        this.riderDirectoryClient = riderDirectoryClient;
        this.maxActiveJobsPerRider = maxActiveJobsPerRider;
    }

    // ============================================= created by order-service

    /**
     * Called by order-service, service to service, once an order is paid for.
     *
     * Creating the same delivery twice is treated as success rather than as an
     * error, so that a retry by order-service cannot produce two jobs for one order.
     */
    @Transactional
    public DeliveryResponse create(CreateDeliveryRequest request) {
        return deliveries.findByOrderReference(request.orderReference())
                .map(existing -> {
                    log.info("Delivery for order {} already exists, returning it", request.orderReference());
                    return DeliveryResponse.from(existing);
                })
                .orElseGet(() -> {
                    Delivery delivery = new Delivery(
                            request.orderReference(),
                            request.orderId(),
                            request.customerId(),
                            request.customerName(),
                            request.customerPhone(),
                            request.restaurantId(),
                            request.restaurantName(),
                            request.pickupAddress(),
                            request.dropoffAddress(),
                            request.estimatedMinutes());

                    Delivery saved = deliveries.save(delivery);
                    log.info("Created delivery {} for order {}", saved.getId(), saved.getOrderReference());
                    return DeliveryResponse.from(saved);
                });
    }

    // ============================================================ rider view

    /** The open job board: everything no rider has taken yet. */
    @Transactional(readOnly = true)
    public List<DeliveryResponse> availableJobs(CallerContext caller) {
        caller.requireRole(UserRole.RIDER, UserRole.ADMIN);
        return deliveries.findByStatusOrderByIdAsc(DeliveryStatus.PENDING_ASSIGNMENT).stream()
                .map(DeliveryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> myJobs(CallerContext caller) {
        caller.requireRole(UserRole.RIDER, UserRole.ADMIN);
        return deliveries.findByRiderIdOrderByIdDesc(caller.userId()).stream()
                .map(DeliveryResponse::from)
                .toList();
    }

    /**
     * A rider claims an unassigned job.
     *
     * The status check is what makes this safe when two riders press Accept at the
     * same moment: the second one finds the job already ASSIGNED and is refused.
     */
    @Transactional
    public DeliveryResponse accept(Long id, CallerContext caller) {
        caller.requireRole(UserRole.RIDER, UserRole.ADMIN);
        Delivery delivery = require(id);

        if (delivery.getStatus() != DeliveryStatus.PENDING_ASSIGNMENT) {
            throw new BusinessRuleException("Delivery " + delivery.getOrderReference()
                    + " has already been taken by another rider");
        }

        long activeJobs = deliveries.countByRiderIdAndStatusIn(caller.userId(), ACTIVE_FOR_RIDER);
        if (activeJobs >= maxActiveJobsPerRider) {
            throw new BusinessRuleException("You already have " + activeJobs
                    + " active deliveries, which is the maximum of " + maxActiveJobsPerRider);
        }

        String riderName = riderDirectoryClient.findRider(caller.userId())
                .map(RiderDirectoryClient.RiderSummary::fullName)
                .orElse(caller.email());

        delivery.assignTo(caller.userId(), riderName);
        deliveries.save(delivery);
        log.info("Rider {} accepted delivery {} for order {}", riderName, id, delivery.getOrderReference());

        return DeliveryResponse.from(delivery);
    }

    /**
     * Allows a restaurant owner or administrator to assign (or reassign) a delivery
     * job to a specific rider before it is picked up.
     */
    @Transactional
    public DeliveryResponse assign(Long id, Long riderId, CallerContext caller) {
        caller.requireRole(UserRole.ADMIN, UserRole.RESTAURANT_OWNER);
        Delivery delivery = require(id);

        if (delivery.getStatus() != DeliveryStatus.PENDING_ASSIGNMENT
                && delivery.getStatus() != DeliveryStatus.ASSIGNED) {
            throw new BusinessRuleException("Delivery " + delivery.getOrderReference()
                    + " is already " + delivery.getStatus() + " and can no longer be assigned");
        }

        if (riderId.equals(delivery.getRiderId())) {
            return DeliveryResponse.from(delivery);
        }

        RiderDirectoryClient.RiderSummary rider = riderDirectoryClient.findRider(riderId)
                .orElseThrow(() -> new BusinessRuleException("Could not find rider #" + riderId + " in user-service"));

        if (!"RIDER".equalsIgnoreCase(rider.role())) {
            throw new BusinessRuleException(rider.fullName() + " is not a delivery rider account");
        }
        if (!rider.active()) {
            throw new BusinessRuleException("Rider " + rider.fullName() + " is currently inactive");
        }

        long activeJobs = deliveries.countByRiderIdAndStatusIn(riderId, ACTIVE_FOR_RIDER);
        if (activeJobs >= maxActiveJobsPerRider) {
            throw new BusinessRuleException(rider.fullName() + " already has " + activeJobs
                    + " active deliveries, which is the maximum of " + maxActiveJobsPerRider);
        }

        delivery.assignTo(rider.id(), rider.fullName());
        deliveries.save(delivery);
        log.info("Staff {} assigned delivery {} for order {} to rider {}",
                caller.email(), id, delivery.getOrderReference(), rider.fullName());

        return DeliveryResponse.from(delivery);
    }

    /**
     * Moves a delivery along and pushes the matching order status to order-service.
     * This is the outbound inter-service call of this service.
     */
    @Transactional
    public DeliveryResponse changeStatus(Long id, DeliveryStatusChangeRequest request, CallerContext caller) {
        Delivery delivery = require(id);
        requireOwnJobOrAdmin(delivery, caller);

        switch (request.status()) {
            // order-service is told FIRST in both cases. If it refuses the transition
            // it throws, and the delivery is left untouched rather than drifting out
            // of step with the order.
            case PICKED_UP -> {
                requireCurrent(delivery, DeliveryStatus.ASSIGNED, "picked up");
                orderStatusClient.pushOrderStatus(delivery.getOrderReference(), "OUT_FOR_DELIVERY");
                delivery.markPickedUp();
            }
            case DELIVERED -> {
                requireCurrent(delivery, DeliveryStatus.PICKED_UP, "delivered");
                orderStatusClient.pushOrderStatus(delivery.getOrderReference(), "DELIVERED");
                delivery.markDelivered();
            }
            case CANCELLED -> {
                if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
                    throw new BusinessRuleException("A delivered job can no longer be cancelled");
                }
                delivery.cancel(request.reason() == null ? "Cancelled by staff" : request.reason());
            }
            default -> throw new BusinessRuleException(
                    "A delivery can only be moved to PICKED_UP, DELIVERED or CANCELLED");
        }

        deliveries.save(delivery);
        return DeliveryResponse.from(delivery);
    }

    // ================================================================= reads

    @Transactional(readOnly = true)
    public DeliveryResponse findById(Long id, CallerContext caller) {
        Delivery delivery = require(id);
        requireVisibleTo(delivery, caller);
        return DeliveryResponse.from(delivery);
    }

    /** Used by the customer order-tracking page. */
    @Transactional(readOnly = true)
    public DeliveryResponse findByOrderReference(String orderReference, CallerContext caller) {
        Delivery delivery = deliveries.findByOrderReference(orderReference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No delivery found for order " + orderReference));
        requireVisibleTo(delivery, caller);
        return DeliveryResponse.from(delivery);
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> forRestaurant(Long restaurantId, CallerContext caller) {
        caller.requireRole(UserRole.RESTAURANT_OWNER, UserRole.ADMIN);
        return deliveries.findByRestaurantIdOrderByIdDesc(restaurantId).stream()
                .map(DeliveryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> findAll(CallerContext caller) {
        caller.requireRole(UserRole.ADMIN);
        return deliveries.findAllByOrderByIdDesc().stream()
                .map(DeliveryResponse::from)
                .toList();
    }

    // =============================================================== helpers

    private void requireCurrent(Delivery delivery, DeliveryStatus expected, String action) {
        if (delivery.getStatus() != expected) {
            throw new BusinessRuleException("A delivery that is " + delivery.getStatus()
                    + " cannot be marked as " + action + "; it must be " + expected + " first");
        }
    }

    private void requireOwnJobOrAdmin(Delivery delivery, CallerContext caller) {
        if (caller.isAdmin()) {
            return;
        }
        if (delivery.getRiderId() == null || !delivery.getRiderId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only update a delivery that is assigned to you");
        }
    }

    private void requireVisibleTo(Delivery delivery, CallerContext caller) {
        if (caller.hasRole(UserRole.ADMIN, UserRole.RIDER, UserRole.RESTAURANT_OWNER)) {
            return;
        }
        if (!delivery.getCustomerId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only track your own deliveries");
        }
    }

    private Delivery require(Long id) {
        return deliveries.findById(id).orElseThrow(() -> new ResourceNotFoundException("Delivery", id));
    }
}
