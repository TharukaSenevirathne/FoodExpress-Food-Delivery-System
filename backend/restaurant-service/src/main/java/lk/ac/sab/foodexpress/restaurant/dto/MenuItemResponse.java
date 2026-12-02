package lk.ac.sab.foodexpress.restaurant.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lk.ac.sab.foodexpress.restaurant.domain.MenuItem;

import java.math.BigDecimal;

/**
 * JSON / XML view of a dish.
 *
 * The same record is rendered by two Jackson factories: the JSON one by default and
 * the XML one when the request carries "Accept: application/xml".
 */
@JacksonXmlRootElement(localName = "menuItem")
public record MenuItemResponse(
        Long id,
        Long restaurantId,
        String name,
        String description,
        String category,
        BigDecimal price,
        String imageUrl,
        boolean available,
        boolean vegetarian) {

    public static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getRestaurant().getId(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getPrice(),
                item.getImageUrl(),
                item.isAvailable(),
                item.isVegetarian());
    }
}
