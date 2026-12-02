package lk.ac.sab.foodexpress.order.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * The REST client side.
 *
 * The @LoadBalanced annotation is what turns a normal RestClient into a
 * service-discovery aware one. After it is applied, a URL like
 *
 *     http://RESTAURANT-SERVICE/api/restaurants/1/menu/validate
 *
 * is not resolved by DNS. Spring Cloud LoadBalancer intercepts the call, asks Eureka
 * for the instances registered under the name RESTAURANT-SERVICE, chooses one and
 * rewrites the URL to its real host and port before the request goes out.
 *
 * Timeouts are set deliberately: without them a slow downstream service would hold
 * the checkout request open until the user gives up.
 */
@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));

        return RestClient.builder().requestFactory(requestFactory);
    }
}
