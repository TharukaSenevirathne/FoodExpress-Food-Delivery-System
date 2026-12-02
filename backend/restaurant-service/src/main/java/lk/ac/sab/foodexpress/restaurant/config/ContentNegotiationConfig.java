package lk.ac.sab.foodexpress.restaurant.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets one endpoint serve two data-exchange formats.
 *
 * Two ways to ask for XML instead of JSON:
 *
 *   1. The HTTP Accept header, which is the correct REST mechanism:
 *        curl http://localhost:8080/api/restaurants/1 -H "Accept: application/xml"
 *
 *   2. A ?format=xml query parameter, enabled here because it can be typed straight
 *      into a browser address bar during the live demonstration:
 *        http://localhost:8080/api/restaurants/1?format=xml
 *
 * When neither is given the response defaults to JSON.
 */
@Configuration
public class ContentNegotiationConfig implements WebMvcConfigurer {

    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer
                .favorParameter(true)
                .parameterName("format")
                .ignoreAcceptHeader(false)
                .defaultContentType(MediaType.APPLICATION_JSON)
                .mediaType("json", MediaType.APPLICATION_JSON)
                .mediaType("xml", MediaType.APPLICATION_XML);
    }
}
