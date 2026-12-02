package lk.ac.sab.foodexpress.payment.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTransactionId(String transactionId);

    Optional<Payment> findFirstByOrderReferenceOrderByIdDesc(String orderReference);

    List<Payment> findAllByOrderByIdDesc();
}
