package lk.ac.sab.foodexpress.user.dto;

import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.user.domain.User;

import java.time.Instant;

/**
 * The public JSON view of a user. The password hash is deliberately absent, which is
 * why the entity is never returned from a controller directly.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address,
        UserRole role,
        boolean active,
        Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAddress(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt());
    }
}
