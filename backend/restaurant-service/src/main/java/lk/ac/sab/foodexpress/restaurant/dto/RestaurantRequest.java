package lk.ac.sab.foodexpress.restaurant.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Body of POST /api/restaurants and PUT /api/restaurants/{id}. */
public record RestaurantRequest(

        @NotBlank(message = "Restaurant name is required")
        @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotBlank(message = "Cuisine is required")
        @Size(max = 60)
        String cuisine,

        @NotBlank(message = "Address is required")
        @Size(max = 200)
        String addressLine,

        @NotBlank(message = "City is required")
        @Size(max = 60)
        String city,

        @Pattern(regexp = "^([+]94|0)[0-9]{9}$",
                 message = "Phone must be a Sri Lankan number such as 0112345678")
        String phone,

        @Size(max = 500)
        String imageUrl,

        @NotNull(message = "Delivery fee is required")
        @DecimalMin(value = "0.00", message = "Delivery fee cannot be negative")
        @Digits(integer = 8, fraction = 2)
        BigDecimal deliveryFee,

        @NotNull(message = "Minimum order amount is required")
        @DecimalMin(value = "0.00", message = "Minimum order amount cannot be negative")
        @Digits(integer = 8, fraction = 2)
        BigDecimal minOrderAmount,

        @Min(value = 5, message = "Preparation time must be at least 5 minutes")
        @Max(value = 180, message = "Preparation time must be at most 180 minutes")
        int preparationMinutes) {
}
