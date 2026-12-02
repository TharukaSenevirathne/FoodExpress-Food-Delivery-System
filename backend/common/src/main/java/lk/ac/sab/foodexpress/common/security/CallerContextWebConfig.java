package lk.ac.sab.foodexpress.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Registers {@link CallerContextArgumentResolver} with Spring MVC. Every service that
 * component-scans lk.ac.sab.foodexpress picks this up automatically.
 */
@Configuration
public class CallerContextWebConfig implements WebMvcConfigurer {

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CallerContextArgumentResolver());
    }
}
