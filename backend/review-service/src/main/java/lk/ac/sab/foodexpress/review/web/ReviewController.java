package lk.ac.sab.foodexpress.review.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.review.dto.RestaurantRatingSummary;
import lk.ac.sab.foodexpress.review.dto.ReviewRequest;
import lk.ac.sab.foodexpress.review.dto.ReviewResponse;
import lk.ac.sab.foodexpress.review.service.ReviewService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Review resources.
 *
 *   POST   /api/reviews                       write a review (verified against the order)
 *   GET    /api/reviews/restaurant/{id}       public ratings of one restaurant
 *   GET    /api/reviews/mine                  the reviews of the signed-in customer
 *   PUT    /api/reviews/{id}                  edit your own review
 *   DELETE /api/reviews/{id}                  remove your own review
 *   GET    /api/reviews                       everything
 *
 * The restaurant endpoint is public: the gateway lets GET /api/reviews/** through
 * without a token, because ratings are part of what a visitor browses before
 * deciding to sign up.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<ReviewResponse> create(@Valid @RequestBody ReviewRequest request,
                                                 CallerContext caller) {
        ReviewResponse created = reviewService.create(request, caller);
        return ResponseEntity.created(URI.create("/api/reviews/" + created.id())).body(created);
    }

    @GetMapping(value = "/restaurant/{restaurantId}", produces = JSON)
    public RestaurantRatingSummary forRestaurant(@PathVariable Long restaurantId) {
        return reviewService.findForRestaurant(restaurantId);
    }

    @GetMapping(value = "/mine", produces = JSON)
    public List<ReviewResponse> mine(CallerContext caller) {
        return reviewService.findMine(caller);
    }

    @GetMapping(produces = JSON)
    public List<ReviewResponse> all() {
        return reviewService.findAll();
    }

    @PutMapping(value = "/{id}", consumes = JSON, produces = JSON)
    public ReviewResponse update(@PathVariable Long id,
                                 @Valid @RequestBody ReviewRequest request,
                                 CallerContext caller) {
        return reviewService.update(id, request, caller);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, CallerContext caller) {
        reviewService.delete(id, caller);
        return ResponseEntity.noContent().build();
    }
}
