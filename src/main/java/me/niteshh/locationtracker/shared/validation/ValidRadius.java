package me.niteshh.locationtracker.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates a geofence trigger radius is within the platform's accuracy floor
 * (50-5000m, see Section 8 "Accuracy floor" and the DB CHECK constraint on
 * {@code reminders.radius_meters}).
 */
@Documented
@Constraint(validatedBy = RadiusValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidRadius {
    String message() default "radiusMeters must be between 50 and 5000";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
