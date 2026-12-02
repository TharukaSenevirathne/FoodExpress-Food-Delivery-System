package lk.ac.sab.foodexpress.user.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.user.dto.AuthResponse;
import lk.ac.sab.foodexpress.user.dto.LoginRequest;
import lk.ac.sab.foodexpress.user.dto.RegisterRequest;
import lk.ac.sab.foodexpress.user.dto.UserResponse;
import lk.ac.sab.foodexpress.user.service.AuthService;
import lk.ac.sab.foodexpress.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * RESTful authentication endpoints, exchanging JSON over HTTP.
 *
 *   POST /api/auth/register  201 Created  - create an account and return a JWT
 *   POST /api/auth/login     200 OK       - exchange credentials for a JWT
 *   GET  /api/auth/me        200 OK       - the profile behind the presented JWT
 *
 * The first two are the only endpoints in the whole platform that the gateway lets
 * through without a token.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    /**
     * HTTP POST creates a new resource, so the response is 201 Created with a
     * Location header pointing at the user that was created.
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity
                .created(URI.create("/api/users/" + response.user().id()))
                .body(response);
    }

    /**
     * Login is a POST rather than a GET even though it reads data: the credentials
     * must travel in the body, never in a URL that would be logged or cached.
     */
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Resolves the caller that the gateway authenticated back into a full profile. */
    @GetMapping("/me")
    public UserResponse currentUser(CallerContext caller) {
        return userService.findById(caller.userId());
    }
}
