package lk.ac.sab.foodexpress.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * payment-service - the only SOAP web service in the platform.
 *
 * Everything else in FoodExpress is RESTful and exchanges JSON. Payments are
 * deliberately different, because payment networks in the real world are the classic
 * SOAP domain: a formal contract (WSDL and XSD), strongly typed XML messages and
 * standardised faults matter more than convenience there.
 *
 * Endpoint : http://localhost:8084/ws
 * WSDL     : http://localhost:8084/ws/payments.wsdl
 *
 * The same two URLs are reachable through the API gateway on port 8080.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class PaymentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
