package lk.ac.sab.foodexpress.restaurant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request of POST /api/restaurants/{restaurantId}/menu/validate.
 *
 * This is the inter-service contract: order-service sends the lines a customer wants
 * to buy, and restaurant-service answers with the authoritative price of each one.
 * Prices are never taken from the browser.
 */
public record MenuValidationRequest(

        @NotEmpty(message = "At least one line is required")
        @Valid
        List<Line> lines) {

    public record Line(

            @NotNull(message = "menuItemId is required")
            Long menuItemId,

            @Min(value = 1, message = "Quantity must be at least 1")
            int quantity) {
    }
}
