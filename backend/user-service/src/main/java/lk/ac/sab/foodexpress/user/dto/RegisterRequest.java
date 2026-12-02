package lk.ac.sab.foodexpress.user.dto;

import jakarta.validation.constraints.*;
import lk.ac.sab.foodexpress.common.security.UserRole;

/**
 * Body of POST /api/auth/register.
 *
 * Every field carries a Bean Validation constraint, so an invalid registration is
 * rejected with HTTP 400 and a list of violations before any service code runs.
 */
public record RegisterRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 3, max = 120, message = "Full name must be between 3 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        @Size(max = 160)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 72, message = "Password must be between 6 and 72 characters")
        String password,

        @Pattern(regexp = "^([+]94|0)[0-9]{9}$",
                 message = "Phone must be a Sri Lankan number such as 0771234567 or +94771234567")
        String phone,

        @Size(max = 255, message = "Address must be at most 255 characters")
        String address,

        @NotNull(message = "Role is required (CUSTOMER, RESTAURANT_OWNER or RIDER)")
        UserRole role) {
}
