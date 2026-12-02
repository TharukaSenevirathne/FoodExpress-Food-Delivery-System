package lk.ac.sab.foodexpress.restaurant.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/** The full menu of one restaurant, in JSON or XML. */
@JacksonXmlRootElement(localName = "menu")
public record MenuResponse(

        Long restaurantId,
        String restaurantName,
        boolean open,
        int count,

        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "menuItem")
        List<MenuItemResponse> items) {
}
