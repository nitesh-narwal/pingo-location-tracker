package me.niteshh.locationtracker.shared.security;

import java.util.List;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import me.niteshh.locationtracker.shared.web.RateLimitFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ContentSecurityPolicyHeaderWriter;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless resource-server security: JWT access tokens validated per-request
 * (no session, no server-side session affinity -- Section 7/13). CORS locked
 * to the configured SPA origin(s) (Section 12). CSRF is disabled globally
 * because every state-changing request is authenticated via the Authorization
 * header, not a cookie -- the one cookie-authenticated endpoint (auth/refresh)
 * carries its own double-submit token check in AuthController instead.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            "/api/v1/config",
            "/api/v1/openapi/**",
            "/api/v1/docs/**",
            "/actuator/health",
            "/actuator/info"
    };

    /** The bundled web app in src/main/resources/static. */
    private static final String[] WEB_APP_FILES = {
            "/", "/index.html", "/app.js", "/native.js", "/scene.js", "/senses.js", "/styles.css", "/sw.js", "/manifest.json",
            "/icons/**", "/vendor/**", "/img/**", "/fonts/**"
    };

    /**
     * The app's own scripts and styles, OpenStreetMap tiles and nothing else. The Android app hands its
     * pages a bridge to the phone, so an injected script must not be able to run at all.
     */
    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self'; "
            + "style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https://tile.openstreetmap.org "
            + "https://*.tile.openstreetmap.org; font-src 'self'; connect-src 'self'; manifest-src 'self'; "
            + "worker-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    /** The API docs page needs inline scripts, so it is the one place without the policy. */
    private static final RequestMatcher NOT_API_DOCS = new NegatedRequestMatcher(new OrRequestMatcher(
            new AntPathRequestMatcher("/api/v1/docs/**"), new AntPathRequestMatcher("/swagger-ui/**"),
            new AntPathRequestMatcher("/api/v1/openapi/**")));

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter,
            RateLimitFilter rateLimitFilter, PingoProperties properties, JsonAuthEntryPoints jsonAuthEntryPoints) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource(properties)))
                .csrf(csrf -> csrf.disable())
                .headers(headers -> headers
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(NOT_API_DOCS,
                                new ContentSecurityPolicyHeaderWriter(CONTENT_SECURITY_POLICY)))
                        .permissionsPolicy(permissions -> permissions
                                .policy("geolocation=(self), camera=(), microphone=(), payment=()")))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jsonAuthEntryPoints)
                        .accessDeniedHandler(jsonAuthEntryPoints))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.GET, WEB_APP_FILES).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(jwtFilter, RateLimitFilter.class);
        return http.build();
    }

    private CorsConfigurationSource corsConfigurationSource(PingoProperties properties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(properties.getCors().getAllowedOrigins().split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Trace-Id", "X-CSRF-Token", "If-None-Match"));
        configuration.setExposedHeaders(List.of("ETag", "X-Trace-Id"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /** Argon2id password hashing (Section 7). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 1 << 16, 3);
    }

}
