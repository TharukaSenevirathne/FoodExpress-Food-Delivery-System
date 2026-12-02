package lk.ac.sab.foodexpress.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * notification-service - customer messages raised by the other services.
 *
 * order-service and delivery-service POST here whenever something happens that the
 * customer should know about. The notification is stored and shown in the bell menu
 * of the React client.
 *
 * Actual delivery to an email or SMS provider is simulated: the service writes the
 * message to its log and records the channel it would have used. Wiring a real SMTP
 * or SMS gateway in would mean replacing one method, not changing the design.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class NotificationServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
