package lk.ac.sab.foodexpress.restaurant.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lk.ac.sab.foodexpress.restaurant.domain.Restaurant;

import java.math.BigDecimal;
import java.time.Instant;

/** JSON / XML view of a restaurant, without its menu. */
@JacksonXmlRootElement(localName = "restaurant")
public record RestaurantResponse(
        Long id,
        Long ownerId,
        String name,
        String description,
        String cuisine,
        String addressLine,
        String city,
        String phone,
        String imageUrl,
        BigDecimal deliveryFee,
        BigDecimal minOrderAmount,
        int preparationMinutes,
        boolean open,
        BigDecimal ratingAverage,
        int ratingCount,
        Instant createdAt) {

    public static RestaurantResponse from(Restaurant r) {
        return new RestaurantResponse(
                r.getId(), r.getOwnerId(), r.getName(), r.getDescription(), r.getCuisine(),
                r.getAddressLine(), r.getCity(), r.getPhone(), r.getImageUrl(),
                r.getDeliveryFee(), r.getMinOrderAmount(), r.getPreparationMinutes(),
                r.isOpen(), r.getRatingAverage(), r.getRatingCount(), r.getCreatedAt());
    }
}
