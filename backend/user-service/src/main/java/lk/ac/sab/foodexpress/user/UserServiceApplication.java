package lk.ac.sab.foodexpress.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * user-service - the identity provider of the FoodExpress platform.
 *
 * Exposes a RESTful JSON API for registration, login and profile management, and is
 * the only service that issues JWTs. The API gateway verifies those tokens with the
 * same shared secret, so no other service needs to understand authentication.
 *
 * scanBasePackages reaches up to lk.ac.sab.foodexpress so the shared error handler
 * and the CallerContext resolver in the 'common' module are picked up.
 */
@SpringBootApplication(scanBasePackages = "lk.ac.sab.foodexpress")
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
