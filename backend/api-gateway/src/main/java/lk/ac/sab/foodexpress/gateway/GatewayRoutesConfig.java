package lk.ac.sab.foodexpress.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The routing table of the platform.
 *
 * Note the "lb://" scheme: it means "load-balanced lookup in Eureka". The gateway
 * asks the registry where USER-SERVICE currently lives and forwards the request
 * there. No host or port of a business service appears anywhere in this file, so
 * services can be moved or scaled without touching the gateway or the client.
 */
@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator foodExpressRoutes(RouteLocatorBuilder builder) {
        return builder.routes()

                // ---- user-service : registration, login, profiles -------------------
                .route("user-service", r -> r
                        .path("/api/auth/**", "/api/users/**")
                        .uri("lb://USER-SERVICE"))

                // ---- restaurant-service : restaurants and their menus ---------------
                .route("restaurant-service", r -> r
                        .path("/api/restaurants/**", "/api/menu-items/**")
                        .uri("lb://RESTAURANT-SERVICE"))

                // ---- order-service : cart checkout, order lifecycle, SOAP traces ----
                .route("order-service", r -> r
                        .path("/api/orders/**", "/api/payments/**")
                        .uri("lb://ORDER-SERVICE"))

                // ---- delivery-service : rider assignment and tracking ---------------
                .route("delivery-service", r -> r
                        .path("/api/deliveries/**", "/api/riders/**")
                        .uri("lb://DELIVERY-SERVICE"))

                // ---- notification-service : customer notifications ------------------
                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .uri("lb://NOTIFICATION-SERVICE"))

                // ---- review-service : ratings and reviews ---------------------------
                .route("review-service", r -> r
                        .path("/api/reviews/**")
                        .uri("lb://REVIEW-SERVICE"))

                // ---- payment-service : SOAP endpoint and WSDL ------------------------
                // Proxied so the SOAP service is reachable on the same host:port as the
                // REST API:  http://localhost:8080/ws/payments.wsdl
                .route("payment-service-soap", r -> r
                        .path("/ws/**")
                        .uri("lb://PAYMENT-SERVICE"))

                .build();
    }
}
