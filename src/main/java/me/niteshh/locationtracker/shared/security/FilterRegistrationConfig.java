package me.niteshh.locationtracker.shared.security;

import me.niteshh.locationtracker.shared.web.RateLimitFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@link JwtAuthenticationFilter} and {@link RateLimitFilter} are
 * {@code @Component}s so {@link SecurityConfig} can wire them into the
 * Spring Security chain with {@code addFilterBefore/After}. But being a
 * {@code @Component} that implements {@code Filter} *also* makes Spring Boot
 * auto-register them a second time as plain servlet-container filters --
 * independent of Spring Security's chain -- so without this, both filters
 * ran twice per request (double-counting every Redis rate-limit increment,
 * parsing the JWT twice). These two beans disable that redundant generic
 * registration; Spring Security still uses the same bean instances directly.
 */
@Configuration
public class FilterRegistrationConfig {

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
