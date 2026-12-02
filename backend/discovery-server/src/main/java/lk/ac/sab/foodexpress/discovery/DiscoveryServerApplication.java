package lk.ac.sab.foodexpress.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Eureka service registry (service discovery).
 *
 * Every other microservice in FoodExpress registers itself here on start-up and
 * looks up its collaborators by logical service name (for example ORDER-SERVICE)
 * instead of by hard-coded host and port. This is the "service discovery"
 * element of the IS 7108 web-service requirements.
 *
 * Dashboard: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
