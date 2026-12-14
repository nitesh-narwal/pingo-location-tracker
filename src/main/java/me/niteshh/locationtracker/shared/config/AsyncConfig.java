package me.niteshh.locationtracker.shared.config;

import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.context.annotation.Configuration;

/**
 * Notification dispatch runs off the request thread (Section 13): the HTTP
 * response for reminder creation / geofence check returns before push
 * delivery completes.
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
