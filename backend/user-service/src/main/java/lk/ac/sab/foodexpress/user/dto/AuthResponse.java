package lk.ac.sab.foodexpress.user.dto;

/**
 * Returned by register and login. The client stores the token and sends it back as
 * "Authorization: Bearer <token>" on every subsequent call to the gateway.
 */
public record AuthResponse(String token, String tokenType, long expiresInSeconds, UserResponse user) {

    public static AuthResponse bearer(String token, long expiresInSeconds, UserResponse user) {
        return new AuthResponse(token, "Bearer", expiresInSeconds, user);
    }
}
