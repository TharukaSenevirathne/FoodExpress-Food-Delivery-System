package lk.ac.sab.foodexpress.review.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByRestaurantIdOrderByIdDesc(Long restaurantId);

    List<Review> findByCustomerIdOrderByIdDesc(Long customerId);

    List<Review> findAllByOrderByIdDesc();

    boolean existsByOrderReference(String orderReference);

    @Query("select avg(r.rating) from Review r where r.restaurantId = :restaurantId")
    Double averageRatingFor(@Param("restaurantId") Long restaurantId);

    long countByRestaurantId(Long restaurantId);
}
