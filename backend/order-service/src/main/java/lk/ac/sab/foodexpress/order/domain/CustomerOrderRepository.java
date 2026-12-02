package lk.ac.sab.foodexpress.order.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByOrderReference(String orderReference);

    List<CustomerOrder> findByCustomerIdOrderByIdDesc(Long customerId);

    List<CustomerOrder> findByRestaurantIdOrderByIdDesc(Long restaurantId);

    List<CustomerOrder> findByStatusOrderByIdDesc(OrderStatus status);

    List<CustomerOrder> findAllByOrderByIdDesc();

    /** Used to build the daily sequence number inside an order reference. */
    long countByOrderReferenceStartingWith(String prefix);
}
