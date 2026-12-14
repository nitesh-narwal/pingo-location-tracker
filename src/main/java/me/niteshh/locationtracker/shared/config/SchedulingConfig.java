package me.niteshh.locationtracker.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Reconciliation/cleanup jobs run on a schedule, off the request path (Section 5.2/13). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
