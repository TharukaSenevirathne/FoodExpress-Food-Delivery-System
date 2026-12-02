package lk.ac.sab.foodexpress.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Only the hashing utility of Spring Security is used, not the whole filter chain:
 * authentication for the platform is handled by the JWT filter in the API gateway.
 *
 * BCrypt salts every hash, so two users with the same password still get different
 * stored values, and a leaked database cannot be reversed into plain passwords.
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
