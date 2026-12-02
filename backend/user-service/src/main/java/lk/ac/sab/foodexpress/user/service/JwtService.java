package lk.ac.sab.foodexpress.user.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lk.ac.sab.foodexpress.user.domain.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Creates the signed JWT that identifies a logged-in user.
 *
 * The token is signed with HMAC-SHA256 using a secret shared with the API gateway.
 * Because the signature covers the claims, the gateway can trust the userId and role
 * it reads out of the token without calling back to this service on every request.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long validitySeconds;

    public JwtService(@Value("${foodexpress.jwt.secret}") String secret,
                      @Value("${foodexpress.jwt.validity-seconds:43200}") long validitySeconds) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.validitySeconds = validitySeconds;
    }

    public String issueToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(validitySeconds);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .claim("fullName", user.getFullName())
                .issuer("foodexpress-user-service")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public long getValiditySeconds() {
        return validitySeconds;
    }
}
