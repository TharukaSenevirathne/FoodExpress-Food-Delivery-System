package lk.ac.sab.foodexpress.delivery.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByOrderReference(String orderReference);

    boolean existsByOrderReference(String orderReference);

    List<Delivery> findByStatusOrderByIdAsc(DeliveryStatus status);

    List<Delivery> findByRiderIdOrderByIdDesc(Long riderId);

    List<Delivery> findByRestaurantIdOrderByIdDesc(Long restaurantId);

    List<Delivery> findAllByOrderByIdDesc();

    long countByRiderIdAndStatusIn(Long riderId, List<DeliveryStatus> statuses);
}
