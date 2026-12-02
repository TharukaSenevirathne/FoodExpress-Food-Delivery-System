package lk.ac.sab.foodexpress.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import io.jsonwebtoken.security.Keys;

/**
 * Validates the JWT that user-service issued, for every route that is not public.
 *
 * Doing this once in the gateway keeps the downstream services simple: they never
 * parse a token themselves, they just read the X-User-Id / X-User-Role headers that
 * this filter adds. Those headers are stripped from the incoming request first, so a
 * client cannot forge an identity by sending them itself.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    /** Routes that may be called without logging in. */
    private static final List<PublicRoute> PUBLIC_ROUTES = List.of(
            new PublicRoute(null, "/actuator/**"),
            new PublicRoute(null, "/api/registry/**"),
            new PublicRoute(null, "/ws/**"),                      // SOAP payment endpoint + WSDL
            new PublicRoute(HttpMethod.POST, "/api/auth/register"),
            new PublicRoute(HttpMethod.POST, "/api/auth/login"),
            new PublicRoute(HttpMethod.GET, "/api/restaurants/**"),// public menu browsing
            new PublicRoute(HttpMethod.GET, "/api/reviews/**"),
            new PublicRoute(HttpMethod.OPTIONS, "/**")             // CORS pre-flight
    );

    private final SecretKey signingKey;

    public JwtAuthenticationFilter(@Value("${foodexpress.jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        boolean publicRoute = isPublic(request);
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        boolean tokenPresented = authorization != null && authorization.startsWith("Bearer ");

        // Public routes use *optional* authentication. Browsing restaurants needs no
        // login, but when a restaurant owner browses while logged in we still forward
        // the identity, so the same endpoint can show them their own restaurants.
        if (!tokenPresented) {
            if (publicRoute) {
                return chain.filter(stripIdentityHeaders(exchange));
            }
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Missing Authorization: Bearer <token> header");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();

            ServerHttpRequest mutated = exchange.getRequest().mutate()
                    .headers(h -> {
                        h.remove("X-User-Id");
                        h.remove("X-User-Email");
                        h.remove("X-User-Role");
                    })
                    .header("X-User-Id", String.valueOf(claims.get("userId")))
                    .header("X-User-Email", claims.getSubject())
                    .header("X-User-Role", String.valueOf(claims.get("role")))
                    .build();

            return chain.filter(exchange.mutate().request(mutated).build());

        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Invalid JWT on request to {}: {}", request.getPath(), ex.getMessage());

            // An expired token must not break an endpoint that needs no login at all;
            // the caller simply continues as an anonymous visitor.
            if (publicRoute) {
                return chain.filter(stripIdentityHeaders(exchange));
            }
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    private boolean isPublic(ServerHttpRequest request) {
        String path = request.getPath().value();
        HttpMethod method = request.getMethod();
        return PUBLIC_ROUTES.stream().anyMatch(route ->
                (route.method() == null || route.method().equals(method)) && MATCHER.match(route.pattern(), path));
    }

    /** A public route must not be able to smuggle in an identity either. */
    private ServerWebExchange stripIdentityHeaders(ServerWebExchange exchange) {
        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .headers(h -> {
                    h.remove("X-User-Id");
                    h.remove("X-User-Email");
                    h.remove("X-User-Role");
                })
                .build();
        return exchange.mutate().request(mutated).build();
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"status":%d,"error":"%s","message":"%s","path":"%s"}"""
                .formatted(status.value(), status.getReasonPhrase(), message, exchange.getRequest().getPath().value());
        return response.writeWith(Mono.just(
                response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }

    @Override
    public int getOrder() {
        return -1; // run before the routing filter
    }

    private record PublicRoute(HttpMethod method, String pattern) {}

    /** Exposed for the registry controller so the demo page can show what is public. */
    public static List<Map<String, String>> publicRouteSummary() {
        return PUBLIC_ROUTES.stream()
                .map(r -> Map.of("method", r.method() == null ? "ANY" : r.method().name(), "pattern", r.pattern()))
                .toList();
    }
}
