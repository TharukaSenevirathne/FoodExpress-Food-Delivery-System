package lk.ac.sab.foodexpress.restaurant.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Body of the menu item create and update endpoints. */
public record MenuItemRequest(

        @NotBlank(message = "Item name is required")
        @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
        String name,

        @Size(max = 400, message = "Description must be at most 400 characters")
        String description,

        @NotBlank(message = "Category is required")
        @Size(max = 60)
        String category,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 8, fraction = 2, message = "Price may have at most two decimal places")
        BigDecimal price,

        @Size(max = 500)
        String imageUrl,

        boolean vegetarian) {
}
