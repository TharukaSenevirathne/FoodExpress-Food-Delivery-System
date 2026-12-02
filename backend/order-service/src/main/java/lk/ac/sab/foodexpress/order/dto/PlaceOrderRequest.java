package lk.ac.sab.foodexpress.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lk.ac.sab.foodexpress.payments.contract.PaymentMethod;

import java.util.List;

/**
 * Body of POST /api/orders - the checkout request.
 *
 * Notice what is NOT in here: no prices and no totals. The client sends only what
 * the customer chose; every amount is calculated server side from data owned by
 * restaurant-service.
 */
public record PlaceOrderRequest(

        @NotNull(message = "restaurantId is required")
        Long restaurantId,

        @NotEmpty(message = "The basket cannot be empty")
        @Valid
        List<Line> items,

        @NotEmpty(message = "A delivery address is required")
        @Size(max = 255, message = "The delivery address must be at most 255 characters")
        String deliveryAddress,

        @Size(max = 255, message = "The delivery note must be at most 255 characters")
        String deliveryNote,

        @NotNull(message = "paymentMethod is required (CARD, CASH_ON_DELIVERY or WALLET)")
        PaymentMethod paymentMethod,

        // ---- only used when paymentMethod is CARD --------------------------

        @Size(max = 120)
        String cardHolderName,

        @Pattern(regexp = "^[0-9 -]{0,25}$", message = "The card number may contain only digits, spaces and dashes")
        String cardNumber,

        @Min(value = 1, message = "The expiry month must be between 1 and 12")
        @Max(value = 12, message = "The expiry month must be between 1 and 12")
        Integer expiryMonth,

        @Min(value = 2024, message = "The expiry year is not valid")
        @Max(value = 2099, message = "The expiry year is not valid")
        Integer expiryYear,

        @Pattern(regexp = "^[0-9]{0,4}$", message = "The security code may contain only digits")
        String cvv) {

    /** One basket line: what the customer wants and how many. */
    public record Line(

            @NotNull(message = "menuItemId is required")
            Long menuItemId,

            @Min(value = 1, message = "Quantity must be at least 1")
            @Max(value = 50, message = "Quantity may not exceed 50 per item")
            int quantity) {
    }
}
