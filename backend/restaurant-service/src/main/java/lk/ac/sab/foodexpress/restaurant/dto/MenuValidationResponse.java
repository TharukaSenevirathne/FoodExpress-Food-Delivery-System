package lk.ac.sab.foodexpress.restaurant.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response of POST /api/restaurants/{restaurantId}/menu/validate.
 *
 * Everything order-service needs to price an order correctly: the current unit price
 * of each dish, whether it is still available, and the delivery terms of the
 * restaurant. If any line is rejected the order is never created.
 */
public record MenuValidationResponse(
        Long restaurantId,
        String restaurantName,
        boolean restaurantOpen,
        BigDecimal deliveryFee,
        BigDecimal minOrderAmount,
        int preparationMinutes,
        BigDecimal itemsTotal,
        List<ValidatedLine> lines,
        List<String> problems) {

    public boolean hasProblems() {
        return problems != null && !problems.isEmpty();
    }

    public record ValidatedLine(
            Long menuItemId,
            String name,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal,
            boolean available) {
    }
}
