package lk.ac.sab.foodexpress.restaurant.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/**
 * A search result.
 *
 * A bare JSON array has no obvious XML equivalent, so the collection is wrapped in an
 * object. That gives the XML representation a proper document element and lets the
 * response also carry the result count:
 *
 *   JSON: {"count":3,"restaurants":[ ... ]}
 *   XML : &lt;restaurants&gt;&lt;count&gt;3&lt;/count&gt;&lt;restaurant&gt; ... &lt;/restaurants&gt;
 */
@JacksonXmlRootElement(localName = "restaurants")
public record RestaurantListResponse(

        int count,

        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "restaurant")
        List<RestaurantResponse> restaurants) {

    public static RestaurantListResponse of(List<RestaurantResponse> restaurants) {
        return new RestaurantListResponse(restaurants.size(), restaurants);
    }
}
