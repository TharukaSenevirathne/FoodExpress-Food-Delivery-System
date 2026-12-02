package lk.ac.sab.foodexpress.user.web;

import jakarta.validation.Valid;
import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.user.dto.ChangePasswordRequest;
import lk.ac.sab.foodexpress.user.dto.UpdateProfileRequest;
import lk.ac.sab.foodexpress.user.dto.UserResponse;
import lk.ac.sab.foodexpress.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * User profile resources.
 *
 * The HTTP verbs follow REST conventions:
 *   GET    /api/users            - list (admin only, optional ?role= filter)
 *   GET    /api/users/{id}       - read one
 *   PUT    /api/users/{id}       - full replace of the editable profile fields
 *   PUT    /api/users/{id}/password - replace the password
 *   PATCH  /api/users/{id}/status   - partial update of a single field
 *   GET    /api/users/{id}/summary  - minimal view, called by other microservices
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) UserRole role, CallerContext caller) {
        if (role == UserRole.RIDER) {
            caller.requireRole(UserRole.ADMIN, UserRole.RESTAURANT_OWNER);
            List<UserResponse> riders = userService.findAll(UserRole.RIDER);
            return caller.isAdmin() ? riders : riders.stream().filter(UserResponse::active).toList();
        }
        caller.requireRole(UserRole.ADMIN);
        return userService.findAll(role);
    }

    @GetMapping("/{id}")
    public UserResponse getOne(@PathVariable Long id, CallerContext caller) {
        caller.requireSelfOrAdmin(id);
        return userService.findById(id);
    }

    @PutMapping("/{id}")
    public UserResponse updateProfile(@PathVariable Long id,
                                      @Valid @RequestBody UpdateProfileRequest request,
                                      CallerContext caller) {
        return userService.updateProfile(id, request, caller);
    }

    /** 204 No Content: the change succeeded and there is nothing useful to return. */
    @PutMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@PathVariable Long id,
                                               @Valid @RequestBody ChangePasswordRequest request,
                                               CallerContext caller) {
        userService.changePassword(id, request, caller);
        return ResponseEntity.noContent().build();
    }

    /** PATCH, not PUT: only the "active" flag is being modified. */
    @PatchMapping("/{id}/status")
    public UserResponse setStatus(@PathVariable Long id,
                                  @RequestBody Map<String, Boolean> body,
                                  CallerContext caller) {
        Boolean active = body.get("active");
        if (active == null) {
            throw new IllegalArgumentException("Body must contain a boolean field named 'active'");
        }
        return userService.setActive(id, active, caller);
    }

    /**
     * Minimal profile for service-to-service use: delivery-service resolves rider
     * names with it and notification-service resolves the customer email address.
     *
     * Those services call this endpoint directly through Eureka rather than through
     * the gateway, so no JWT is involved and no sensitive field is exposed.
     */
    @GetMapping("/{id}/summary")
    public Map<String, Object> summary(@PathVariable Long id) {
        UserResponse user = userService.findById(id);
        return Map.of(
                "id", user.id(),
                "fullName", user.fullName(),
                "email", user.email(),
                "phone", user.phone() == null ? "" : user.phone(),
                "role", user.role().name(),
                "active", user.active());
    }
}
