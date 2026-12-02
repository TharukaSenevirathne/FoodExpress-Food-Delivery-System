package lk.ac.sab.foodexpress.notification.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientIdOrderByIdDesc(Long recipientId);

    List<Notification> findByOrderReferenceOrderByIdDesc(String orderReference);

    List<Notification> findAllByOrderByIdDesc();

    long countByRecipientIdAndReadFlagFalse(Long recipientId);

    @Modifying
    @Query("update Notification n set n.readFlag = true where n.recipientId = :recipientId and n.readFlag = false")
    int markAllRead(@Param("recipientId") Long recipientId);
}
