package lk.ac.sab.foodexpress.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/users/{id}. Email and role are intentionally not editable here. */
public record UpdateProfileRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 3, max = 120, message = "Full name must be between 3 and 120 characters")
        String fullName,

        @Pattern(regexp = "^([+]94|0)[0-9]{9}$",
                 message = "Phone must be a Sri Lankan number such as 0771234567 or +94771234567")
        String phone,

        @Size(max = 255, message = "Address must be at most 255 characters")
        String address) {
}
