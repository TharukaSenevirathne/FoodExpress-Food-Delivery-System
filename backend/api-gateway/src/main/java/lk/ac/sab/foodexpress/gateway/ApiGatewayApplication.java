package lk.ac.sab.foodexpress.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Cloud Gateway - the single HTTP entry point of the FoodExpress platform.
 *
 * The React client never talks to a microservice directly. It sends every REST
 * request to http://localhost:8080 and the gateway:
 *   1. looks the target service up in Eureka by logical name (lb://ORDER-SERVICE),
 *   2. validates the JWT on protected routes,
 *   3. forwards the caller's identity downstream as X-User-* headers.
 *
 * The SOAP endpoint of payment-service is also proxied (/ws/**) so that the whole
 * platform - REST and SOAP - is reachable through one host and port.
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
