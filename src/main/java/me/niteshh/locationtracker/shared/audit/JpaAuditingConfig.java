package me.niteshh.locationtracker.shared.audit;

import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class JpaAuditingConfig {

    /** Reads the authenticated user id from the security context (Section 5.2). */
    @Bean
    public AuditorAware<UUID> auditorAware() {
        return () -> Optional.ofNullable(CurrentUser.idOrNull());
    }
}
