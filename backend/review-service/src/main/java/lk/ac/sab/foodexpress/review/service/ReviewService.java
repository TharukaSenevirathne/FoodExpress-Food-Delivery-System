package lk.ac.sab.foodexpress.review.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.BusinessRuleException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.review.client.OrderVerificationClient;
import lk.ac.sab.foodexpress.review.client.RestaurantRatingClient;
import lk.ac.sab.foodexpress.review.domain.Review;
import lk.ac.sab.foodexpress.review.domain.ReviewRepository;
import lk.ac.sab.foodexpress.review.dto.RestaurantRatingSummary;
import lk.ac.sab.foodexpress.review.dto.ReviewRequest;
import lk.ac.sab.foodexpress.review.dto.ReviewResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Writing and reading restaurant reviews. */
@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);
    private static final String DELIVERED = "DELIVERED";

    private final ReviewRepository reviews;
    private final OrderVerificationClient orderClient;
    private final RestaurantRatingClient restaurantClient;

    public ReviewService(ReviewRepository reviews,
                         OrderVerificationClient orderClient,
                         RestaurantRatingClient restaurantClient) {
        this.reviews = reviews;
        this.orderClient = orderClient;
        this.restaurantClient = restaurantClient;
    }

    /**
     * Stores a verified review and refreshes the restaurant average.
     *
     * The verification is the interesting part: review-service holds no orders of
     * its own, so it asks order-service about the order before trusting the rating.
     */
    @Transactional
    public ReviewResponse create(ReviewRequest request, CallerContext caller) {
        caller.requireRole(UserRole.CUSTOMER, UserRole.ADMIN);

        if (reviews.existsByOrderReference(request.orderReference())) {
            throw new BusinessRuleException(
                    "Order " + request.orderReference() + " has already been reviewed");
        }

        OrderVerificationClient.OrderSummary order = orderClient.findOrder(request.orderReference());

        if (!caller.isAdmin() && !order.customerId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only review an order that you placed yourself");
        }
        if (!DELIVERED.equals(order.status())) {
            throw new BusinessRuleException("Order " + order.orderReference()
                    + " is " + order.status() + ". A restaurant can only be reviewed once the food arrived.");
        }

        Review review = new Review(
                order.restaurantId(),
                order.restaurantName(),
                order.orderReference(),
                caller.userId(),
                order.customerName(),
                request.rating(),
                request.comment());

        Review saved = reviews.save(review);
        log.info("Stored a {} star review of restaurant {} for order {}",
                saved.getRating(), saved.getRestaurantId(), saved.getOrderReference());

        refreshRestaurantRating(saved.getRestaurantId());
        return ReviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public RestaurantRatingSummary findForRestaurant(Long restaurantId) {
        List<ReviewResponse> found = reviews.findByRestaurantIdOrderByIdDesc(restaurantId).stream()
                .map(ReviewResponse::from)
                .toList();

        return new RestaurantRatingSummary(restaurantId, averageFor(restaurantId), found.size(), found);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> findMine(CallerContext caller) {
        return reviews.findByCustomerIdOrderByIdDesc(caller.userId()).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> findAll() {
        return reviews.findAllByOrderByIdDesc().stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Transactional
    public ReviewResponse update(Long id, ReviewRequest request, CallerContext caller) {
        Review review = require(id);

        if (!caller.isAdmin() && !review.getCustomerId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only edit your own review");
        }

        review.edit(request.rating(), request.comment());
        Review saved = reviews.save(review);

        refreshRestaurantRating(saved.getRestaurantId());
        return ReviewResponse.from(saved);
    }

    @Transactional
    public void delete(Long id, CallerContext caller) {
        Review review = require(id);

        if (!caller.isAdmin() && !review.getCustomerId().equals(caller.userId())) {
            throw new AccessDeniedException("You may only delete your own review");
        }

        Long restaurantId = review.getRestaurantId();
        reviews.delete(review);
        reviews.flush();

        refreshRestaurantRating(restaurantId);
    }

    /** Recomputes the average and pushes it to restaurant-service. */
    private void refreshRestaurantRating(Long restaurantId) {
        BigDecimal average = averageFor(restaurantId);
        int count = (int) reviews.countByRestaurantId(restaurantId);
        restaurantClient.pushRating(restaurantId, average, count);
    }

    private BigDecimal averageFor(Long restaurantId) {
        Double average = reviews.averageRatingFor(restaurantId);
        return average == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP);
    }

    private Review require(Long id) {
        return reviews.findById(id).orElseThrow(() -> new ResourceNotFoundException("Review", id));
    }
}
